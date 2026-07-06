package com.cupk.module.oj.service;

import com.cupk.module.oj.entity.OjTestCase;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.*;
import java.nio.file.*;
import java.util.*;

@Slf4j
@Service
public class JudgeService {

    @Value("${edustar.oj.work-dir:uploads/oj}")
    private String workDir;

    private static final String TEMPLATE = "#include <stdio.h>\n\nint main() { %s return 0; }";

    /**
     * 编译 C/C++ 源代码。
     * @return null 表示编译成功；非 null 返回编译错误信息。
     */
    public String compile(String sourceCode, String language, String workId) {
        Path dir = Paths.get(workDir, workId);
        try {
            Files.createDirectories(dir);
            String srcName = "CPP".equals(language) ? "Main.cpp" : "Main.c";
            Path srcFile = dir.resolve(srcName);
            Files.writeString(srcFile, sourceCode);

            ProcessBuilder pb;
            if ("CPP".equals(language)) {
                pb = new ProcessBuilder("g++", "-O2", "-Wall", "-std=c++17", "-o", "Main", srcName);
            } else {
                pb = new ProcessBuilder("gcc", "-O2", "-Wall", "-std=c11", "-o", "Main", srcName);
            }
            pb.directory(dir.toFile());
            pb.redirectErrorStream(true);
            Process p = pb.start();

            StringBuilder errOutput = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(p.getInputStream()))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    errOutput.append(line).append("\n");
                }
            }

            int exitCode = p.waitFor();
            if (exitCode != 0) {
                return errOutput.toString().trim();
            }
            return null; // 编译成功
        } catch (Exception e) {
            return "Compilation error: " + e.getMessage();
        }
    }

    /**
     * 编译 SPJ 源代码。
     * @return null 成功，非 null 编译错误。
     */
    public String compileSPJ(String spjSource, String workId) {
        Path dir = Paths.get(workDir, workId);
        try {
            Files.createDirectories(dir);
            Path srcFile = dir.resolve("Spj.cpp");
            Files.writeString(srcFile, spjSource);

            ProcessBuilder pb = new ProcessBuilder("g++", "-O2", "-Wall", "-std=c++17", "-o", "Spj", "Spj.cpp");
            pb.directory(dir.toFile());
            pb.redirectErrorStream(true);
            Process p = pb.start();

            StringBuilder errOutput = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(p.getInputStream()))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    errOutput.append(line).append("\n");
                }
            }
            int exitCode = p.waitFor();
            if (exitCode != 0) {
                return errOutput.toString().trim();
            }
            return null;
        } catch (Exception e) {
            return "SPJ compilation error: " + e.getMessage();
        }
    }

    /**
     * 执行判题。遍历所有测试用例，逐个执行并比对。
     */
    public JudgeResult judge(String workId, List<OjTestCase> testCases,
                              int timeLimitMs, int memoryLimitKb, String language,
                              String judgeMode, String spjSource) {
        JudgeResult result = new JudgeResult();
        result.details = new ArrayList<>();

        Path dir = Paths.get(workDir, workId);
        Path executable = dir.resolve("Main");
        if (!Files.exists(executable)) {
            result.status = "CE";
            return result;
        }

        boolean isSpj = "SPJ".equals(judgeMode);
        Path spjExec = dir.resolve("Spj");
        if (isSpj && !Files.exists(spjExec)) {
            result.status = "CE";
            return result;
        }

        int passed = 0;
        int total = testCases.size();
        long maxTime = 0;
        long maxMemory = 0;

        for (OjTestCase tc : testCases) {
            TestPointResult tpr = isSpj
                ? runSingleSPJ(dir, executable, spjExec, tc, timeLimitMs, memoryLimitKb)
                : runSingle(dir, executable, tc, timeLimitMs, memoryLimitKb, language);
            result.details.add(tpr);
            maxTime = Math.max(maxTime, tpr.timeMs);
            maxMemory = Math.max(maxMemory, tpr.memoryKb);

            if (!"AC".equals(tpr.status)) {
                result.status = tpr.status;
                break;
            }
            passed++;
        }

        if (passed == total) {
            result.status = "AC";
        }
        result.passedCount = passed;
        result.totalCount = total;
        result.maxTimeMs = (int) maxTime;
        result.maxMemoryKb = (int) maxMemory;
        return result;
    }

    private TestPointResult runSingleSPJ(Path dir, Path executable, Path spjExec,
                                           OjTestCase tc, int timeLimitMs, int memoryLimitKb) {
        TestPointResult tpr = new TestPointResult();
        tpr.testCaseId = tc.getId();

        try {
            // 写入输入文件
            Path inputFile = dir.resolve("input.txt");
            Files.writeString(inputFile, tc.getInputData());
            Path expectedFile = dir.resolve("expected.txt");
            Files.writeString(expectedFile, tc.getExpectedOutput());
            Path outputFile = dir.resolve("output.txt");

            // 运行用户程序
            ProcessBuilder userPb = new ProcessBuilder("./Main");
            userPb.directory(dir.toFile());
            userPb.redirectInput(inputFile.toFile());
            userPb.redirectOutput(outputFile.toFile());
            userPb.redirectError(new File("/dev/null"));

            long startTime = System.currentTimeMillis();
            Process userP = userPb.start();
            boolean finished = userP.waitFor(timeLimitMs + 1000, java.util.concurrent.TimeUnit.MILLISECONDS);
            if (!finished) {
                userP.destroyForcibly();
                tpr.status = "TLE";
                tpr.timeMs = timeLimitMs;
                return tpr;
            }
            long elapsed = System.currentTimeMillis() - startTime;
            tpr.timeMs = (int) elapsed;

            if (userP.exitValue() != 0) {
                tpr.status = "RE";
                return tpr;
            }

            // 运行 SPJ
            // SPJ 参数: input_file user_output_file expected_output_file
            ProcessBuilder spjPb = new ProcessBuilder("./Spj",
                    "input.txt", "output.txt", "expected.txt");
            spjPb.directory(dir.toFile());
            spjPb.redirectErrorStream(true);

            long spjStart = System.currentTimeMillis();
            Process spjP = spjPb.start();
            boolean spjFinished = spjP.waitFor(10000, java.util.concurrent.TimeUnit.MILLISECONDS);
            if (!spjFinished) {
                spjP.destroyForcibly();
                tpr.status = "TLE";
                return tpr;
            }

            int spjExit = spjP.exitValue();
            // SPJ 退出码 0 表示 AC，非 0 表示 WA
            tpr.status = spjExit == 0 ? "AC" : "WA";

        } catch (Exception e) {
            tpr.status = "RE";
            tpr.errorMsg = e.getMessage();
        }

        return tpr;
    }

    private TestPointResult runSingle(Path dir, Path executable, OjTestCase tc,
                                       int timeLimitMs, int memoryLimitKb, String language) {
        TestPointResult tpr = new TestPointResult();
        tpr.testCaseId = tc.getId();

        try {
            // 写入输入文件
            Path inputFile = dir.resolve("input.txt");
            Files.writeString(inputFile, tc.getInputData());

            ProcessBuilder pb = new ProcessBuilder("./Main");
            pb.directory(dir.toFile());
            pb.redirectInput(inputFile.toFile());
            pb.redirectErrorStream(false);

            long startTime = System.currentTimeMillis();
            Process p = pb.start();

            // 读取输出
            StringBuilder stdout = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(p.getInputStream()))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    stdout.append(line).append("\n");
                }
            }

            boolean finished = p.waitFor(timeLimitMs + 1000, java.util.concurrent.TimeUnit.MILLISECONDS);
            if (!finished) {
                p.destroyForcibly();
                tpr.status = "TLE";
                tpr.timeMs = timeLimitMs;
                return tpr;
            }

            long elapsed = System.currentTimeMillis() - startTime;
            tpr.timeMs = (int) elapsed;

            int exitCode = p.exitValue();
            if (exitCode != 0) {
                tpr.status = "RE";
                return tpr;
            }

            // 精确比对（trim 首尾空白）
            String userOutput = stdout.toString().trim();
            String expected = tc.getExpectedOutput().trim();

            if (userOutput.equals(expected)) {
                tpr.status = "AC";
            } else {
                tpr.status = "WA";
            }

        } catch (Exception e) {
            tpr.status = "RE";
            tpr.errorMsg = e.getMessage();
        }

        return tpr;
    }

    public void cleanup(String workId) {
        try {
            Path dir = Paths.get(workDir, workId);
            if (Files.exists(dir)) {
                Files.walk(dir).sorted(Comparator.reverseOrder()).forEach(p -> {
                    try { Files.delete(p); } catch (Exception ignored) { }
                });
            }
        } catch (Exception ignored) { }
    }

    // ==================== 结果类 ====================

    @lombok.Data
    public static class JudgeResult {
        private String status;
        private int passedCount;
        private int totalCount;
        private int maxTimeMs;
        private int maxMemoryKb;
        private List<TestPointResult> details;
    }

    @lombok.Data
    public static class TestPointResult {
        private int testCaseId;
        private String status;
        private int timeMs;
        private int memoryKb;
        private String errorMsg;
    }
}
