package com.cupk.module.oj.service;

import com.cupk.module.oj.entity.OjTestCase;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class JudgeService {

    private final SandboxService sandboxService;

    @Value("${edustar.oj.work-dir:uploads/oj}")
    private String workDir;

    private static final String TEMPLATE = "#include <stdio.h>\n\nint main() { %s return 0; }";

    /**
     * 编译 C/C++ 源代码。
     * Docker 可用时在容器内编译（生成 Linux ELF），否则用宿主机编译器。
     * @return null 表示编译成功；非 null 返回编译错误信息。
     */
    public String compile(String sourceCode, String language, String workId) {
        Path dir = Paths.get(workDir, workId);
        try {
            Files.createDirectories(dir);

            if (sandboxService.isDockerAvailable()) {
                return sandboxService.compileInDocker(sourceCode, language, dir, "Main");
            }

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
     * Docker 可用时在容器内编译，否则用宿主机编译器。
     * @return null 成功，非 null 编译错误。
     */
    public String compileSPJ(String spjSource, String workId) {
        Path dir = Paths.get(workDir, workId);
        try {
            Files.createDirectories(dir);

            if (sandboxService.isDockerAvailable()) {
                return sandboxService.compileInDocker(spjSource, "CPP", dir, "Spj");
            }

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
            Path inputFile = dir.resolve("input.txt");
            Files.writeString(inputFile, tc.getInputData());
            Path expectedFile = dir.resolve("expected.txt");
            Files.writeString(expectedFile, tc.getExpectedOutput() != null ? tc.getExpectedOutput() : "");

            // 用户程序经沙箱执行，SPDocker模式下output已写入 output.txt
            SandboxResult result = sandboxService.execute(dir, "Main", inputFile, timeLimitMs, memoryLimitKb);
            tpr.timeMs = result.getTimeMs();

            if (result.getStatus() != null) {
                tpr.status = result.getStatus();
                return tpr;
            }

            if (result.getExitCode() != 0) {
                tpr.status = "RE";
                return tpr;
            }

            // 确保output.txt存在（ProcessBuilder回退时需手动写出）
            Path outputFile = dir.resolve("output.txt");
            if (!Files.exists(outputFile) || Files.size(outputFile) == 0) {
                Files.writeString(outputFile, result.getStdout() != null ? result.getStdout() : "");
            }

            int spjExit;
            if (sandboxService.isDockerAvailable()) {
                spjExit = sandboxService.runTrustedInDocker(dir, "Spj",
                    "input.txt", "output.txt", "expected.txt");
            } else {
                ProcessBuilder spjPb = new ProcessBuilder("./Spj",
                        "input.txt", "output.txt", "expected.txt");
                spjPb.directory(dir.toFile());
                spjPb.redirectErrorStream(true);

                long spjStart = System.currentTimeMillis();
                Process spjP = spjPb.start();
                boolean spjFinished = spjP.waitFor(10000, TimeUnit.MILLISECONDS);
                if (!spjFinished) {
                    spjP.destroyForcibly();
                    tpr.status = "TLE";
                    return tpr;
                }
                spjExit = spjP.exitValue();
            }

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
            Path inputFile = dir.resolve("input.txt");
            Files.writeString(inputFile, tc.getInputData());

            SandboxResult result = sandboxService.execute(dir, "Main", inputFile, timeLimitMs, memoryLimitKb);
            tpr.timeMs = result.getTimeMs();

            // 沙箱已判定异常状态（TLE/MLE/RE）
            if (result.getStatus() != null) {
                tpr.status = result.getStatus();
                return tpr;
            }

            if (result.getExitCode() != 0) {
                tpr.status = "RE";
                return tpr;
            }

            String userOutput = result.getStdout() != null ? result.getStdout().trim() : "";
            String expected = tc.getExpectedOutput() != null ? tc.getExpectedOutput().trim() : "";

            log.debug("TestCase {}: userOutput='{}' vs expected='{}'", tc.getId(), userOutput, expected);

            if (userOutput.equals(expected)) {
                tpr.status = "AC";
            } else {
                tpr.status = "WA";
                tpr.errorMsg = "WA: expected='" + expected + "', actual='" + userOutput + "'";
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
