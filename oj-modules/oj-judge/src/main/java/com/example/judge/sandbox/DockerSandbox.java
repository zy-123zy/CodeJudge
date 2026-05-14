package com.example.judge.sandbox;



import com.github.dockerjava.api.DockerClient;

import com.github.dockerjava.api.async.ResultCallback;

import com.github.dockerjava.api.command.CreateContainerResponse;

import com.github.dockerjava.api.model.HostConfig;

import org.slf4j.Logger;

import org.slf4j.LoggerFactory;



import org.apache.commons.compress.archivers.tar.TarArchiveEntry;

import org.apache.commons.compress.archivers.tar.TarArchiveInputStream;

import org.apache.commons.compress.archivers.tar.TarArchiveOutputStream;



import com.github.dockerjava.api.model.Statistics;



import java.io.ByteArrayInputStream;

import java.io.ByteArrayOutputStream;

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

    protected static final long TIMEOUT_BUFFER = 1;
    protected static final int COMPILE_TIMEOUT_MS = 30_000;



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

                        COMPILE_TIMEOUT_MS, memoryLimit, true);

                if ((int) compileResult.get("exitCode") != 0) {

                    String stderr = (String) compileResult.get("stderr");

                    String stdout = (String) compileResult.get("stdout");

                    if (stderr != null && !stderr.isBlank()) {

                        compileError = stderr;

                    } else if (stdout != null && !stdout.isBlank()) {

                        compileError = stdout;

                    } else {

                        compileError = "Compile error (no output)";

                    }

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



                // 判定结果（优先级：TLE > MLE > RE > CE/WA）

                if (exitCode == 124 || execResult.get("tle") == Boolean.TRUE) {

                    // 超时（timeout 命令返回 124 或被我们判定为 TLE）

                    results.add(buildResult(false, null, "Time Limit Exceeded", timeUsed, memUsed, "tle"));

                } else if (execResult.get("mle") == Boolean.TRUE) {

                    // 内存超限

                    results.add(buildResult(false, null, "Memory Limit Exceeded", timeUsed, memUsed, "mle"));

                } else if (exitCode != 0) {

                    // 运行时错误

                    String stderr = (String) execResult.getOrDefault("stderr", "Runtime Error");

                    results.add(buildResult(false, null, stderr, timeUsed, memUsed, "re"));

                } else if (execResult.get("outputFileReadable") == Boolean.FALSE) {

                    // 输出文件无法读取（Docker 故障或文件系统异常），不可用空字符串参与对比

                    results.add(buildResult(false, null,

                            "Sandbox Error: output file not readable", timeUsed, memUsed, "re"));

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

        return runInDocker(command, workDir, timeLimitMs, memoryLimitKb, false);

    }



    protected Map<String, Object> runInDocker(String[] command, Path workDir, int timeLimitMs, int memoryLimitKb, boolean saveArtifacts) {

        Map<String, Object> result = new LinkedHashMap<>();

        result.put("exitCode", -1);

        result.put("stdout", "");

        result.put("stderr", "");

        result.put("timeUsed", 0);

        result.put("memoryUsed", 0L);

        result.put("tle", false);

        result.put("outputFileReadable", false);



        String containerId = null;

        long startTime = System.currentTimeMillis();



        try {

            // 内存限制：KB -> MB，最小 64MB

            long memoryLimitMb = Math.max(64, memoryLimitKb / 1024);



            HostConfig hostConfig = HostConfig.newHostConfig()

                    .withMemory(memoryLimitMb * 1024 * 1024)

                    .withMemorySwap(memoryLimitMb * 1024 * 1024)

                    .withNanoCPUs(1_000_000_000L)

                    .withNetworkMode("none")

                    .withPrivileged(false);



            // 使用 timeout 包装执行命令（向上取整 + 1s buffer）

            int timeoutSeconds = (int) Math.ceil((double) timeLimitMs / 1000) + (int) TIMEOUT_BUFFER;

            String[] wrappedCmd = buildTimeoutCommand(command, timeoutSeconds);



            CreateContainerResponse container = dockerClient.createContainerCmd(getImageName())

                    .withCmd(wrappedCmd)

                    .withHostConfig(hostConfig)

                    .withWorkingDir(CONTAINER_WORKDIR)

                    .withUser("nobody")

                    .exec();



            containerId = container.getId();



            // 通过 docker cp 将代码文件复制到容器（兼容本地 & 远程 Docker）

            copyWorkDirToContainer(containerId, workDir);



            // 启动容器

            dockerClient.startContainerCmd(containerId).exec();



            // 等待容器完成（带超时）

            boolean completed = dockerClient.waitContainerCmd(containerId)

                    .exec(new ResultCallback.Adapter<>())

                    .awaitCompletion(timeoutSeconds + 5, TimeUnit.SECONDS);



            // 时间测量：墙上时钟（真实耗时，不截断）

            long endTime = System.currentTimeMillis();

            int timeUsed = (int) (endTime - startTime);



            if (!completed) {

                result.put("tle", true);

                result.put("timeUsed", timeUsed);

                result.put("exitCode", 124);

            } else {

                result.put("timeUsed", timeUsed);

            }



            // 收集 stdout/stderr（通过 docker cp 读取输出文件）

            try {

                String stdout = readFileFromContainer(containerId, CONTAINER_WORKDIR + "/output.txt");

                String stderr = readFileFromContainer(containerId, CONTAINER_WORKDIR + "/error.txt");



                result.put("stdout", stdout != null ? stdout : "");

                result.put("stderr", stderr != null ? stderr : "");

                // 标记输出文件是否可读，为 null 表示文件不存在或读取失败，

                // execute() 会据此将用例判为 RE，防止空输出误判通过

                result.put("outputFileReadable", stdout != null);

            } catch (Exception e) {

                log.debug("读取容器输出异常: {}", e.getMessage());

            }



            // 获取 exit code（docker-java 3.3.4 中 getExitCode() 已过时，用 getExitCodeLong()）

            try {

                var inspect = dockerClient.inspectContainerCmd(containerId).exec();

                if (inspect.getState() != null) {

                    Long exitCodeLong = inspect.getState().getExitCodeLong();

                    result.put("exitCode", exitCodeLong != null ? exitCodeLong.intValue() : -1);

                }

            } catch (Exception e) {

                log.debug("读取容器状态异常: {}", e.getMessage());

            }



            // 内存测量：通过 docker stats 采样容器内存使用

            // 在容器停止后但仍存在时采样，获取最终内存统计

            try {

                // docker-java 3.3.4: StatsCmd.exec() 返回 void，不能赋值给变量

                dockerClient.statsCmd(containerId)

                        .withNoStream(true)

                        .exec(new ResultCallback.Adapter<Statistics>() {

                            @Override

                            public void onNext(Statistics statistics) {

                                throw new StatsCollectedException(statistics);

                            }

                        });

                // statsCmd 是异步的，上面 onNext 通过异常传递结果

            } catch (StatsCollectedException sce) {

                Statistics stats = sce.getStats();

                if (stats != null && stats.getMemoryStats() != null

                        && stats.getMemoryStats().getUsage() != null) {

                    // docker-java 3.3.4 MemoryStatsConfig.getUsage() 返回当前内存使用量（bytes）

                    // StatsConfig 无 get(String) 方法，直接使用 getUsage() 作为内存度量

                    long usage = stats.getMemoryStats().getUsage();

                    result.put("memoryUsed", usage / 1024); // bytes → KB

                }

            } catch (Exception e) {

                log.debug("读取容器内存统计异常: {}", e.getMessage());

            }



            // MLE 判定：内存峰值超过题目限制且 exitCode 非零（OOM Kill 表现为非零退出）

            // 注意：Docker 设了 memory limit，OOM 时容器被 kill（exitCode 137）

            Object memUsedObj = result.get("memoryUsed");

            long memUsedKb = memUsedObj instanceof Number ? ((Number) memUsedObj).longValue() : 0L;

            if (memUsedKb > memoryLimitKb) {

                result.put("mle", true);

            }



            // Save build artifacts (compiled classes, binaries) back to temp dir

            if (saveArtifacts && containerId != null) {

                try {

                    copyContainerOutputToTemp(containerId, workDir);

                } catch (Exception e) {

                    log.debug("Failed to save build artifacts: {}", e.getMessage());

                }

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

     * 将本地 workDir 中的所有文件打包为 tar 并通过 docker cp 传输到容器内。

     * <p>

     * 替代 bind mount，兼容远程 Docker daemon（VM / TCP）。

     */

    private void copyWorkDirToContainer(String containerId, Path workDir) throws IOException {

        ByteArrayOutputStream byteOut = new ByteArrayOutputStream();

        try (TarArchiveOutputStream tarOut = new TarArchiveOutputStream(byteOut)) {

            tarOut.setLongFileMode(TarArchiveOutputStream.LONGFILE_POSIX);

            File[] files = workDir.toFile().listFiles();

            if (files != null) {

                for (File file : files) {

                    if (file.isFile()) {

                        TarArchiveEntry entry = new TarArchiveEntry(file, file.getName());

                        tarOut.putArchiveEntry(entry);

                        Files.copy(file.toPath(), tarOut);

                        tarOut.closeArchiveEntry();

                    }

                }

            }

        }

        try (InputStream in = new ByteArrayInputStream(byteOut.toByteArray())) {

            dockerClient.copyArchiveToContainerCmd(containerId)

                    .withTarInputStream(in)

                    .withRemotePath(CONTAINER_WORKDIR)

                    .exec();

        }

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

        String wrapped = "if [ -f " + CONTAINER_WORKDIR + "/input.txt ]; then timeout " + timeoutSeconds + " " + innerCmd + " > " + CONTAINER_WORKDIR + "/output.txt" + " 2> " + CONTAINER_WORKDIR + "/error.txt" + " < " + CONTAINER_WORKDIR + "/input.txt" + "; else timeout " + timeoutSeconds + " " + innerCmd + " > " + CONTAINER_WORKDIR + "/output.txt" + " 2> " + CONTAINER_WORKDIR + "/error.txt" + "; fi";



        return new String[]{"/bin/sh", "-c", wrapped};

    }



    /**

     * 从容器中读取文件内容（通过 docker cp，解析 tar 流获取实际文件内容）

     *

     * @return 文件内容，若文件不存在或读取失败返回 null

     */

    private String readFileFromContainer(String containerId, String containerPath) {

        try (InputStream inputStream = dockerClient.copyArchiveFromContainerCmd(containerId, containerPath).exec();

             TarArchiveInputStream tarIn = new TarArchiveInputStream(inputStream)) {

            TarArchiveEntry entry = tarIn.getNextTarEntry();

            if (entry != null) {

                return new String(tarIn.readAllBytes(), StandardCharsets.UTF_8);

            }

            // 文件不存在于容器中

            log.warn("容器中文件不存在: containerId={}, path={}", containerId, containerPath);

            return null;

        } catch (Exception e) {

            log.warn("读取容器文件失败, containerId={}, path={}, error={}",

                    containerId, containerPath, e.getMessage());

            return null;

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



    /**

     * Copy compiled artifacts (class files, binaries) from container back to temp dir.

     */

    private void copyContainerOutputToTemp(String containerId, Path workDir) {

        try (InputStream in = dockerClient.copyArchiveFromContainerCmd(containerId, "/judge").exec();

             TarArchiveInputStream tarIn = new TarArchiveInputStream(in)) {

            TarArchiveEntry entry;

            while ((entry = tarIn.getNextTarEntry()) != null) {

                String name = entry.getName(); int slash = name.indexOf('/'); if (slash >= 0) name = name.substring(slash + 1); if (name.isEmpty()) continue;

                if ("output.txt".equals(name) || "error.txt".equals(name)) continue;

                Path target = workDir.resolve(name);

                Files.copy(tarIn, target, java.nio.file.StandardCopyOption.REPLACE_EXISTING);

            }

        } catch (Exception e) {

            log.debug("Copy container output failed: {}", e.getMessage());

        }

    }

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



    /**

     * 内部异常：用于从 docker stats 异步回调中同步传递 Statistics 对象。

     * docker-java statsCmd 是异步的，通过在 onNext 中抛出此异常将结果传递到调用方。

     */

    private static class StatsCollectedException extends RuntimeException {

        private final Statistics stats;



        StatsCollectedException(Statistics stats) {

            super("Stats collected");

            this.stats = stats;

        }



        Statistics getStats() {

            return stats;

        }

    }

}
