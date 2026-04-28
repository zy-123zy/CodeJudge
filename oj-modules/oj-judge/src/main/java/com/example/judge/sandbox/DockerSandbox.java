package com.example.judge.sandbox;

import com.github.dockerjava.api.DockerClient;
import com.github.dockerjava.api.async.ResultCallback;
import com.github.dockerjava.api.command.CreateContainerResponse;
import com.github.dockerjava.api.model.Bind;
import com.github.dockerjava.api.model.HostConfig;
import com.github.dockerjava.api.model.Volume;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.apache.commons.compress.archivers.tar.TarArchiveEntry;
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream;

import java.io.Closeable;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * Docker 判题沙箱抽象基类
 * <p>
 * 子类实现编译和执行命令，基类负责容器生命周期管理和资源限制。
 */
public abstract class DockerSandbox {

    private static final Logger log = LoggerFactory.getLogger(DockerSandbox.class);

    /** 容器内工作目录 */
    protected static final String CONTAINER_WORKDIR = "/judge";

    /** 额外缓冲时间（秒），用于编译步骤 */
    protected static final long TIMEOUT_BUFFER = 2;

    protected final DockerClient dockerClient;

    protected DockerSandbox(DockerClient dockerClient) {
        this.dockerClient = dockerClient;
    }

    /**
     * 返回编译命令（若无编译步骤返回 null）
     */
    protected abstract String[] getCompileCommand(Path workDir);

    /**
     * 返回执行命令
     *
     * @param memoryLimitKb 内存限制（KB），子类可用此参数设置语言级内存限制
     */
    protected abstract String[] getExecuteCommand(int memoryLimitKb);

    /**
     * 返回源文件名
     */
    protected abstract String getSourceFileName();

    /**
     * 返回 Docker 镜像名
     */
    protected abstract String getImageName();

    /**
     * 执行判题
     *
     * @param code        源代码
     * @param language    编程语言
     * @param timeLimit   时间限制（ms）
     * @param memoryLimit 内存限制（KB）
     * @param testCases   测试用例列表（每个 Map 含 input / expectedOutput）
     * @return 判题结果列表
     */
    public List<Map<String, Object>> execute(String code, String language,
                                              int timeLimit, int memoryLimit,
                                              List<Map<String, String>> testCases) {
        List<Map<String, Object>> results = new ArrayList<>();
        String sandboxId = UUID.randomUUID().toString().substring(0, 8);
        Path tempDir = null;

        try {
            // 1. 创建临时工作目录
            tempDir = Files.createTempDirectory("judge-" + sandboxId);

            // 2. 写入源代码文件
            writeCodeFile(tempDir, code);

            // 3. 编译（如果有编译步骤）
            String compileError = null;
            String[] compileCmd = getCompileCommand(tempDir);
            if (compileCmd != null) {
                Map<String, Object> compileResult = runInDocker(compileCmd, tempDir,
                        timeLimit + (int) TIMEOUT_BUFFER * 1000, memoryLimit);
                if ((int) compileResult.get("exitCode") != 0) {
                    compileError = (String) compileResult.getOrDefault("stderr",
                            compileResult.getOrDefault("stdout", "Compile error"));
                }
            }

            // 若编译失败，所有测试用例标记 CE
            if (compileError != null) {
                for (int i = 0; i < testCases.size(); i++) {
                    Map<String, Object> r = buildResult(false, null, compileError, 0, 0, "ce");
                    results.add(r);
                }
                return results;
            }

            // 4. 逐一执行每个测试用例
            int maxTime = 0;
            long maxMemory = 0;

            for (Map<String, String> testCase : testCases) {
                String input = testCase.get("input");
                String expectedOutput = testCase.get("expectedOutput") != null
                        ? testCase.get("expectedOutput") : testCase.get("expected");

                // 写入输入文件
                writeInputFile(tempDir, input);

                // 执行
                Map<String, Object> execResult = runInDocker(getExecuteCommand(memoryLimit), tempDir,
                        timeLimit, memoryLimit);

                int exitCode = (int) execResult.get("exitCode");
                int timeUsed = (int) execResult.getOrDefault("timeUsed", 0);
                long memUsed = (long) execResult.getOrDefault("memoryUsed", 0L);

                if (timeUsed > maxTime) maxTime = timeUsed;
                if (memUsed > maxMemory) maxMemory = memUsed;

                // 判定结果
                if (exitCode == 124 || execResult.get("tle") == Boolean.TRUE) {
                    // 超时（timeout 命令返回 124 或被我们判定为 TLE）
                    results.add(buildResult(false, null, "Time Limit Exceeded", timeUsed, memUsed, "tle"));
                } else if (exitCode != 0) {
                    // 运行时错误
                    String stderr = (String) execResult.getOrDefault("stderr", "Runtime Error");
                    results.add(buildResult(false, null, stderr, timeUsed, memUsed, "re"));
                } else {
                    // 对比输出
                    String actualOutput = ((String) execResult.getOrDefault("stdout", "")).trim();
                    String expected = expectedOutput != null ? expectedOutput.trim() : "";

                    boolean passed = actualOutput.equals(expected);
                    String status = passed ? "accepted" : "wa";
                    String error = passed ? null : "Wrong Answer";
                    results.add(buildResult(passed, actualOutput, error, timeUsed, memUsed, status));
                }
            }

        } catch (Exception e) {
            log.error("Sandbox 执行异常, sandboxId={}", sandboxId, e);
            // 异常时添加一个 RE 结果
            results.add(buildResult(false, null, "Sandbox Error: " + e.getMessage(), 0, 0, "re"));
        } finally {
            // 5. 清理临时目录
            cleanupTempDir(tempDir);
        }

        return results;
    }

    /**
     * 在 Docker 容器中执行命令
     */
    protected Map<String, Object> runInDocker(String[] command, Path workDir, int timeLimitMs, int memoryLimitKb) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("exitCode", -1);
        result.put("stdout", "");
        result.put("stderr", "");
        result.put("timeUsed", 0);
        result.put("memoryUsed", 0L);
        result.put("tle", false);

        String containerId = null;
        long startTime = System.currentTimeMillis();

        try {
            // 内存限制：KB -> MB，最小 64MB
            long memoryLimitMb = Math.max(64, memoryLimitKb / 1024);

            HostConfig hostConfig = HostConfig.newHostConfig()
                    .withCpuCount(1L)
                    .withMemory(memoryLimitMb * 1024 * 1024)
                    .withMemorySwap(memoryLimitMb * 1024 * 1024)
                    .withNanoCPUs(1_000_000_000L)
                    .withBinds(new Bind(workDir.toAbsolutePath().toString(),
                            new Volume(CONTAINER_WORKDIR)))
                    .withNetworkMode("none")
                    .withPrivileged(false)
                    .withReadonlyRootfs(true);

            // 使用 timeout 包装执行命令（timeLimitMs + 2s buffer）
            int timeoutSeconds = timeLimitMs / 1000 + (int) TIMEOUT_BUFFER;
            String[] wrappedCmd = buildTimeoutCommand(command, timeoutSeconds);

            CreateContainerResponse container = dockerClient.createContainerCmd(getImageName())
                    .withCmd(wrappedCmd)
                    .withHostConfig(hostConfig)
                    .withWorkingDir(CONTAINER_WORKDIR)
                    .withUser("nobody")
                    .exec();

            containerId = container.getId();

            // 启动容器
            dockerClient.startContainerCmd(containerId).exec();

            // 等待容器完成（带超时）
            boolean completed = dockerClient.waitContainerCmd(containerId)
                    .exec(new ResultCallback.Adapter<>())
                    .awaitCompletion(timeoutSeconds + 5, TimeUnit.SECONDS);

            // 时间测量：墙上时钟（优先），docker stats API 作为 future enhancement
            // NOTE: docker-java statsCmd 在 3.3.4 中 CPU 统计字段命名有版本差异，
            // 为实现稳健性当前使用墙上时钟并通过 Math.min 限制不超过题目时限。
            long endTime = System.currentTimeMillis();
            int timeUsed = (int) (endTime - startTime);

            // 限制 timeUsed 不超过题目的时间限制 + buffer
            timeUsed = Math.min(timeUsed, timeLimitMs + 2000);

            if (!completed) {
                result.put("tle", true);
                result.put("timeUsed", timeLimitMs + 2000);
                result.put("exitCode", 124);
            } else {
                result.put("timeUsed", Math.min(timeUsed, timeLimitMs));
            }

            // 收集 stdout/stderr（通过 logs）
            try {
                var logStream = dockerClient.logContainerCmd(containerId)
                        .withStdOut(true)
                        .withStdErr(true)
                        .exec(new ResultCallback.Adapter<>());

                // 从容器获取输出（简化实现：用 docker cp 或 logs）
                String stdout = readFileFromContainer(containerId, CONTAINER_WORKDIR + "/output.txt");
                String stderr = readFileFromContainer(containerId, CONTAINER_WORKDIR + "/error.txt");

                result.put("stdout", stdout != null ? stdout : "");
                result.put("stderr", stderr != null ? stderr : "");
            } catch (Exception e) {
                log.debug("读取容器输出异常: {}", e.getMessage());
            }

            // 获取 exit code
            try {
                var inspect = dockerClient.inspectContainerCmd(containerId).exec();
                if (inspect.getState() != null) {
                    result.put("exitCode", inspect.getState().getExitCode() != null
                            ? inspect.getState().getExitCode() : -1);
                }
            } catch (Exception e) {
                log.debug("读取容器状态异常: {}", e.getMessage());
            }

        } catch (Exception e) {
            log.error("Docker 容器执行异常", e);
            result.put("exitCode", -1);
            result.put("stderr", "Container execution error: " + e.getMessage());
        } finally {
            // 清理容器
            if (containerId != null) {
                try {
                    dockerClient.removeContainerCmd(containerId).withForce(true).exec();
                } catch (Exception ignored) {
                }
            }
        }

        return result;
    }

    /**
     * 构建 timeout 包装的命令
     */
    private String[] buildTimeoutCommand(String[] command, int timeoutSeconds) {
        // 使用 sh -c "timeout <seconds> <command>" 包装
        StringBuilder cmdBuilder = new StringBuilder();
        for (String part : command) {
            cmdBuilder.append(part).append(" ");
        }

        String innerCmd = cmdBuilder.toString().trim();
        String wrapped = "timeout " + timeoutSeconds + " " + innerCmd
                + " > " + CONTAINER_WORKDIR + "/output.txt"
                + " 2> " + CONTAINER_WORKDIR + "/error.txt";

        return new String[]{"/bin/sh", "-c", wrapped};
    }

    /**
     * 从容器中读取文件内容（通过 docker cp，解析 tar 流获取实际文件内容）
     */
    private String readFileFromContainer(String containerId, String containerPath) {
        try (InputStream inputStream = dockerClient.copyArchiveFromContainerCmd(containerId, containerPath).exec();
             TarArchiveInputStream tarIn = new TarArchiveInputStream(inputStream)) {
            TarArchiveEntry entry = tarIn.getNextTarEntry();
            if (entry != null) {
                return new String(tarIn.readAllBytes(), StandardCharsets.UTF_8);
            }
            return "";
        } catch (Exception e) {
            log.debug("读取容器文件失败, containerId={}, path={}, error={}",
                    containerId, containerPath, e.getMessage());
            return "";
        }
    }

    /**
     * 写入源代码文件
     */
    private void writeCodeFile(Path workDir, String code) throws IOException {
        File sourceFile = new File(workDir.toFile(), getSourceFileName());
        try (FileWriter writer = new FileWriter(sourceFile)) {
            writer.write(code);
        }
    }

    /**
     * 写入输入文件
     */
    protected void writeInputFile(Path workDir, String input) throws IOException {
        File inputFile = new File(workDir.toFile(), "input.txt");
        try (FileWriter writer = new FileWriter(inputFile)) {
            writer.write(input != null ? input : "");
        }
    }

    /**
     * 构建单个测试用例的结果
     */
    private Map<String, Object> buildResult(boolean passed, String actualOutput, String error,
                                            long timeUsed, long memoryUsed, String status) {
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("passed", passed);
        r.put("actualOutput", actualOutput);
        r.put("error", error);
        r.put("timeUsed", timeUsed);
        r.put("memoryUsed", memoryUsed);
        r.put("status", status);
        return r;
    }

    /**
     * 清理临时目录
     */
    private void cleanupTempDir(Path tempDir) {
        if (tempDir != null && Files.exists(tempDir)) {
            try {
                Files.walk(tempDir)
                        .sorted(Comparator.reverseOrder())
                        .forEach(path -> {
                            try {
                                Files.delete(path);
                            } catch (IOException ignored) {
                            }
                        });
            } catch (IOException ignored) {
            }
        }
    }
}
