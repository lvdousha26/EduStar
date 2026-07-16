package com.cupk.module.oj.service;

import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
public class SandboxService {

    @Value("${edustar.oj.sandbox.image:edustar/sandbox:latest}")
    private String sandboxImage;

    private boolean dockerAvailable;

    public boolean isDockerAvailable() {
        return dockerAvailable;
    }

    @PostConstruct
    public void init() {
        dockerAvailable = pingDocker() && hasImage();
        if (dockerAvailable) {
            log.info("Docker sandbox enabled — image: {}", sandboxImage);
        } else {
            log.warn("Docker sandbox unavailable — falling back to ProcessBuilder (no isolation)");
        }
    }

    /**
     * 执行程序，Docker 优先（含资源限制+安全隔离），不可用时回退 ProcessBuilder。
     *
     * @param workDir  工作目录（含可执行文件）
     * @param exeName  可执行文件名（如 "Main"）
     * @param inputFile stdin 重定向来源文件
     * @param timeLimitMs 时间限制 ms
     * @param memoryLimitKb 内存限制 KB
     */
    public SandboxResult execute(Path workDir, String exeName,
                                  Path inputFile, int timeLimitMs,
                                  int memoryLimitKb) {
        if (dockerAvailable) {
            try {
                return executeDocker(workDir, exeName, inputFile, timeLimitMs, memoryLimitKb);
            } catch (Exception e) {
                log.warn("Docker execution failed, falling back to ProcessBuilder: {}", e.getMessage());
            }
        }
        return executeProcess(workDir, exeName, inputFile, timeLimitMs);
    }

    // ==================== Docker 模式 ====================

    private SandboxResult executeDocker(Path workDir, String exeName,
                                         Path inputFile, int timeLimitMs,
                                         int memoryLimitKb) throws Exception {
        String workPath = workDir.toAbsolutePath().toString().replace('\\', '/');
        int timeoutSec = Math.max(1, (int) Math.ceil(timeLimitMs / 1000.0));
        int memMB = Math.max(16, (int) Math.ceil(memoryLimitKb / 1024.0));
        String inputName = inputFile.getFileName().toString();

        // 容器内脚本: timeout 限时执行（SIGTERM→124; +200ms后SIGKILL），结果写文件
        String innerCmd = String.format(
            "timeout --kill-after=1s %ds ./%s < %s > output.txt 2> error.txt; echo $? > exit.txt",
            timeoutSec, exeName, inputName
        );

        ProcessBuilder pb = new ProcessBuilder(
            "docker", "run", "--rm",
            "--memory", memMB + "m",
            "--memory-swap", memMB + "m",
            "--cpus", "1.0",
            "--network", "none",
            "--read-only",
            "--tmpfs", "/tmp:rw,noexec,nosuid,size=32m",
            "--security-opt", "no-new-privileges:true",
            "--cap-drop", "ALL",
            "--pids-limit", "10",
            "--ulimit", "nofile=32:32",
            "-v", workPath + ":/work:rw",
            "-w", "/work",
            sandboxImage,
            "sh", "-c", innerCmd
        );
        pb.redirectErrorStream(true);

        SandboxResult result = new SandboxResult();
        long start = System.currentTimeMillis();
        Process p = pb.start();
        boolean finished = p.waitFor(timeLimitMs + 5000, TimeUnit.MILLISECONDS);
        long elapsed = System.currentTimeMillis() - start;
        result.setTimeMs((int) elapsed);

        if (!finished) {
            p.destroyForcibly();
            result.setStatus("TLE");
            result.setTimeMs(timeLimitMs);
            return result;
        }

        int dockerExit = p.exitValue();
        Path exitFile = workDir.resolve("exit.txt");

        int innerExit = -1;
        if (Files.exists(exitFile)) {
            try {
                innerExit = Integer.parseInt(Files.readString(exitFile).trim());
            } catch (NumberFormatException ignored) {}
        }

        if (dockerExit != 0) {
            // 容器被 Docker 杀死（OOM → 137）
            log.debug("Docker exit={}, innerExit={}, elapsed={}ms", dockerExit, innerExit, elapsed);
            if (dockerExit == 137) {
                result.setStatus("MLE");
            } else {
                result.setStatus("RE");
            }
            return result;
        }

        // 容器正常退出，根据 timeout 退出码判断
        switch (innerExit) {
            case 0:
                // 程序正常退出，读取输出待比对
                result.setExitCode(0);
                Path outputFile = workDir.resolve("output.txt");
                if (Files.exists(outputFile)) {
                    result.setStdout(Files.readString(outputFile));
                } else {
                    result.setStdout("");
                }
                break;
            case 124:
                result.setStatus("TLE");
                result.setTimeMs(timeLimitMs);
                break;
            case 139:
                result.setStatus("RE");
                break;
            default:
                result.setStatus("RE");
                Path errorFile = workDir.resolve("error.txt");
                if (Files.exists(errorFile)) {
                    String err = Files.readString(errorFile).trim();
                    if (!err.isEmpty()) {
                        result.setErrorMsg(err);
                    }
                }
                break;
        }

        return result;
    }

    // ==================== ProcessBuilder 回退模式 ====================

    private SandboxResult executeProcess(Path workDir, String exeName,
                                          Path inputFile, int timeLimitMs) {
        SandboxResult result = new SandboxResult();

        try {
            ProcessBuilder pb = new ProcessBuilder("./" + exeName);
            pb.directory(workDir.toFile());
            pb.redirectInput(inputFile.toFile());
            pb.redirectErrorStream(true);

            long start = System.currentTimeMillis();
            Process p = pb.start();

            StringBuilder stdout = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(p.getInputStream()))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    stdout.append(line).append("\n");
                }
            }

            boolean finished = p.waitFor(timeLimitMs + 1000, TimeUnit.MILLISECONDS);
            long elapsed = System.currentTimeMillis() - start;
            result.setTimeMs((int) elapsed);

            if (!finished) {
                p.destroyForcibly();
                result.setStatus("TLE");
                result.setTimeMs(timeLimitMs);
                return result;
            }

            int exitCode = p.exitValue();
            result.setExitCode(exitCode);
            result.setStdout(stdout.toString());
            if (exitCode != 0) {
                result.setErrorMsg("进程异常退出，退出码: " + exitCode + "，输出: " + stdout.toString().trim());
            }

        } catch (Exception e) {
            result.setStatus("RE");
            result.setErrorMsg(e.getMessage());
        }

        return result;
    }

    // ==================== Docker 编译 ====================

    private static final String GCC_IMAGE = "gcc:bookworm";

    /**
     * 在 Docker 中编译 C/C++ 源代码，生成 Linux ELF 可执行文件。
     * @return null 成功；非 null 编译错误信息。
     */
    public String compileInDocker(String sourceCode, String language, Path workDir, String outputName) {
        String srcName = "CPP".equals(language) ? (outputName + ".cpp") : (outputName + ".c");
        try {
            Files.writeString(workDir.resolve(srcName), sourceCode);
            String workPath = workDir.toAbsolutePath().toString().replace('\\', '/');

            ProcessBuilder pb;
            if ("CPP".equals(language)) {
                pb = new ProcessBuilder("docker", "run", "--rm",
                    "-v", workPath + ":/work:rw", "-w", "/work",
                    GCC_IMAGE,
                    "g++", "-O2", "-Wall", "-std=c++17", "-o", outputName, srcName);
            } else {
                pb = new ProcessBuilder("docker", "run", "--rm",
                    "-v", workPath + ":/work:rw", "-w", "/work",
                    GCC_IMAGE,
                    "gcc", "-O2", "-Wall", "-std=c11", "-o", outputName, srcName);
            }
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
            return "Compilation error: " + e.getMessage();
        }
    }

    /**
     * 在 Docker 中运行可信程序（如 SPJ），给予宽松限制。
     * @return 进程退出码，超时返回 -1。
     */
    public int runTrustedInDocker(Path workDir, String exeName, String... args) {
        try {
            String workPath = workDir.toAbsolutePath().toString().replace('\\', '/');
            String fullExe = "./" + exeName;

            ProcessBuilder pb = new ProcessBuilder("docker", "run", "--rm",
                "--memory=512m", "--cpus=1.0", "--network=none",
                "-v", workPath + ":/work:rw", "-w", "/work",
                sandboxImage,
                "timeout", "--kill-after=1s", "10s", fullExe);
            for (String arg : args) {
                pb.command().add(arg);
            }
            pb.redirectErrorStream(true);
            Process p = pb.start();
            boolean finished = p.waitFor(15, TimeUnit.SECONDS);
            if (!finished) {
                p.destroyForcibly();
                return -1;
            }
            return p.exitValue();
        } catch (Exception e) {
            return -1;
        }
    }

    // ==================== 工具方法 ====================

    private boolean pingDocker() {
        try {
            Process p = new ProcessBuilder("docker", "version").start();
            return p.waitFor(5, TimeUnit.SECONDS) && p.exitValue() == 0;
        } catch (Exception e) {
            return false;
        }
    }

    private boolean hasImage() {
        try {
            Process p = new ProcessBuilder("docker", "image", "inspect", sandboxImage).start();
            return p.waitFor(10, TimeUnit.SECONDS) && p.exitValue() == 0;
        } catch (Exception e) {
            log.warn("Sandbox image '{}' not found — build via: backend/sandbox/build-image.sh", sandboxImage);
            return false;
        }
    }
}
