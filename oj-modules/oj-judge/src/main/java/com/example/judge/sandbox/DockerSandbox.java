package com.example.judge.sandbox;

import com.github.dockerjava.api.DockerClient;
import com.github.dockerjava.api.async.ResultCallback;
import com.github.dockerjava.api.command.CreateContainerResponse;
import com.github.dockerjava.api.model.HostConfig;
import com.github.dockerjava.api.model.Statistics;
import org.apache.commons.compress.archivers.tar.TarArchiveEntry;
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream;
import org.apache.commons.compress.archivers.tar.TarArchiveOutputStream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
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
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Docker judge sandbox base class.
 */
public abstract class DockerSandbox {

    private static final Logger log = LoggerFactory.getLogger(DockerSandbox.class);

    protected static final String CONTAINER_WORKDIR = "/judge";

    /** Extra seconds added to the timeout wrapper so a limit boundary is not killed early. */
    protected static final long TIMEOUT_BUFFER = 1;
    protected static final int COMPILE_TIMEOUT_MS = 30_000;

    protected final DockerClient dockerClient;

    protected DockerSandbox(DockerClient dockerClient) {
        this.dockerClient = dockerClient;
    }

    /**
     * Return the compile command, or null when the language needs no compile step.
     */
    protected abstract String[] getCompileCommand(Path workDir);

    /**
     * Return the execute command for one test case.
     */
    protected abstract String[] getExecuteCommand(int memoryLimitKb);

    protected abstract String getSourceFileName();

    protected abstract String getImageName();

    /**
     * Execute every test case. Each test case gets a fresh temporary container.
     */
    public List<Map<String, Object>> execute(String code, String language,
                                              int timeLimit, int memoryLimit,
                                              List<Map<String, String>> testCases) {
        List<Map<String, Object>> results = new ArrayList<>();
        String sandboxId = UUID.randomUUID().toString().substring(0, 8);
        Path tempDir = null;

        try {
            tempDir = Files.createTempDirectory("judge-" + sandboxId);
            writeCodeFile(tempDir, code);

            String compileError = null;
            String[] compileCmd = getCompileCommand(tempDir);
            if (compileCmd != null) {
                Map<String, Object> compileResult = runInDocker(compileCmd, tempDir,
                        COMPILE_TIMEOUT_MS, memoryLimit, true);
                if ((int) compileResult.get("exitCode") != 0
                        || Boolean.TRUE.equals(compileResult.get("tle"))) {
                    if (Boolean.TRUE.equals(compileResult.get("tle"))) {
                        compileError = "Compile Timeout Exceeded";
                    } else {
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
            }

            if (compileError != null) {
                for (int i = 0; i < testCases.size(); i++) {
                    results.add(buildResult(false, null, compileError, 0, 0, "ce"));
                }
                return results;
            }

            for (int i = 0; i < testCases.size(); i++) {
                writeInputFile(tempDir, i, testCases.get(i).get("input"));
            }

            List<Map<String, Object>> caseResults = runAllCasesInDocker(
                    getBatchExecuteCommand(timeLimit, memoryLimit, testCases.size()),
                    tempDir, timeLimit, memoryLimit, testCases.size());

            for (int i = 0; i < testCases.size(); i++) {
                Map<String, Object> execResult = caseResults.get(i);
                String expectedOutput = testCases.get(i).get("expectedOutput") != null
                        ? testCases.get(i).get("expectedOutput") : testCases.get(i).get("expected");

                int exitCode = (int) execResult.get("exitCode");
                int timeUsed = (int) execResult.getOrDefault("timeUsed", 0);
                long memUsed = (long) execResult.getOrDefault("memoryUsed", 0L);

                if (exitCode == 124 || execResult.get("tle") == Boolean.TRUE) {
                    results.add(buildResult(false, null, "Time Limit Exceeded", timeUsed, memUsed, "tle"));
                } else if (execResult.get("mle") == Boolean.TRUE) {
                    results.add(buildResult(false, null, "Memory Limit Exceeded", timeUsed, memUsed, "mle"));
                } else if (exitCode != 0) {
                    String stderr = (String) execResult.getOrDefault("stderr", "Runtime Error");
                    results.add(buildResult(false, null, stderr, timeUsed, memUsed, "re"));
                } else if (execResult.get("outputFileReadable") == Boolean.FALSE) {
                    results.add(buildResult(false, null,
                            "Sandbox Error: output file not readable", timeUsed, memUsed, "re"));
                } else {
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
            results.add(buildResult(false, null, "Sandbox Error: " + e.getMessage(), 0, 0, "re"));
        } finally {
            cleanupTempDir(tempDir);
        }

        return results;
    }

    protected Map<String, Object> runInDocker(String[] command, Path workDir, int timeLimitMs, int memoryLimitKb) {
        return runInDocker(command, workDir, timeLimitMs, memoryLimitKb, false);
    }

    protected Map<String, Object> runInDocker(String[] command, Path workDir, int timeLimitMs, int memoryLimitKb,
                                              boolean saveArtifacts) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("exitCode", -1);
        result.put("stdout", "");
        result.put("stderr", "");
        result.put("timeUsed", 0);
        result.put("memoryUsed", 0L);
        result.put("tle", false);
        result.put("outputFileReadable", false);

        String containerId = null;
        long startTime = 0L;
        MemorySampler memorySampler = null;

        try {
            long memoryLimitMb = Math.max(64, memoryLimitKb / 1024);

            HostConfig hostConfig = HostConfig.newHostConfig()
                    .withMemory(memoryLimitMb * 1024 * 1024)
                    .withMemorySwap(memoryLimitMb * 1024 * 1024)
                    .withNanoCPUs(1_000_000_000L)
                    .withNetworkMode("none")
                    .withPrivileged(false);

            int timeoutSeconds = (int) Math.ceil((double) timeLimitMs / 1000) + (int) TIMEOUT_BUFFER;
            String[] wrappedCmd = buildTimeoutCommand(command, timeoutSeconds);

            CreateContainerResponse container = dockerClient.createContainerCmd(getImageName())
                    .withCmd(wrappedCmd)
                    .withHostConfig(hostConfig)
                    .withWorkingDir(CONTAINER_WORKDIR)
                    .withUser("nobody")
                    .exec();

            containerId = container.getId();

            // Copy code/input into the container via docker cp (also works with remote daemons).
            copyWorkDirToContainer(containerId, workDir);

            dockerClient.startContainerCmd(containerId).exec();
            startTime = System.currentTimeMillis();

            // Sample peak memory while the container is running; stats has no data after it stops.
            try {
                memorySampler = new MemorySampler(dockerClient, containerId);
                memorySampler.start();
            } catch (Exception e) {
                log.debug("启动容器内存采样失败: {}", e.getMessage());
            }

            boolean completed = dockerClient.waitContainerCmd(containerId)
                    .exec(new ResultCallback.Adapter<>())
                    .awaitCompletion(timeoutSeconds + 5, TimeUnit.SECONDS);

            // Real elapsed time, excluding container creation/copy overhead.
            long endTime = System.currentTimeMillis();
            int timeUsed = (int) (endTime - startTime);

            if (!completed) {
                result.put("tle", true);
                result.put("timeUsed", timeUsed);
                result.put("exitCode", 124);
            } else {
                result.put("timeUsed", timeUsed);
                // timeout has a +1s buffer, so a completed run can still exceed the real limit.
                if (timeUsed >= timeLimitMs) {
                    result.put("tle", true);
                }
            }

            try {
                String stdout = readFileFromContainer(containerId, CONTAINER_WORKDIR + "/output.txt");
                String stderr = readFileFromContainer(containerId, CONTAINER_WORKDIR + "/error.txt");

                result.put("stdout", stdout != null ? stdout : "");
                result.put("stderr", stderr != null ? stderr : "");
                result.put("outputFileReadable", stdout != null);
            } catch (Exception e) {
                log.debug("读取容器输出异常: {}", e.getMessage());
            }

            int exitCode = -1;
            try {
                var inspect = dockerClient.inspectContainerCmd(containerId).exec();
                if (inspect.getState() != null) {
                    Long exitCodeLong = inspect.getState().getExitCodeLong();
                    exitCode = exitCodeLong != null ? exitCodeLong.intValue() : -1;
                    result.put("exitCode", exitCode);
                }
            } catch (Exception e) {
                log.debug("读取容器状态异常: {}", e.getMessage());
            }

            long memUsedKb = memorySampler != null ? memorySampler.awaitPeakKb() : 0L;
            result.put("memoryUsed", memUsedKb);

            // OOM kill exits with 137; also flag when sampled usage exceeds the configured limit.
            if (exitCode == 137 || memUsedKb > memoryLimitKb) {
                result.put("mle", true);
            }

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
            if (memorySampler != null) {
                memorySampler.awaitPeakKb();
            }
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
     * Build the command that runs every test case inside one container. Each case gets its own
     * timeout, input/output/error files, exit-code file and measured time file, so the caller
     * can still classify TLE/MLE/RE per case without paying per-container startup cost.
     */
    protected String[] getBatchExecuteCommand(int timeLimitMs, int memoryLimitKb, int testCaseCount) {
        String[] execCmd = getExecuteCommand(memoryLimitKb);
        StringBuilder quotedCmd = new StringBuilder();
        for (String part : execCmd) {
            if (quotedCmd.length() > 0) {
                quotedCmd.append(' ');
            }
            quotedCmd.append(shellQuote(part));
        }

        int timeoutSeconds = (int) Math.ceil((double) timeLimitMs / 1000) + (int) TIMEOUT_BUFFER;
        StringBuilder script = new StringBuilder("set +e\n");
        for (int i = 0; i < testCaseCount; i++) {
            String inputPath = CONTAINER_WORKDIR + "/input_" + i + ".txt";
            String outputPath = CONTAINER_WORKDIR + "/output_" + i + ".txt";
            String errorPath = CONTAINER_WORKDIR + "/error_" + i + ".txt";
            String codePath = CONTAINER_WORKDIR + "/code_" + i + ".txt";
            String timePath = CONTAINER_WORKDIR + "/time_" + i + ".txt";

            script.append("start=$(date +%s%N); ");
            script.append("timeout ").append(timeoutSeconds).append(' ').append(quotedCmd);
            script.append(" < ").append(inputPath);
            script.append(" > ").append(outputPath);
            script.append(" 2> ").append(errorPath);
            script.append("; echo $? > ").append(codePath);
            script.append("; end=$(date +%s%N); echo $(((end-start)/1000000)) > ").append(timePath);
            script.append('\n');
        }
        return new String[]{"/bin/sh", "-c", script.toString()};
    }

    /**
     * Run all test cases in a single container and collect per-case results.
     */
    protected List<Map<String, Object>> runAllCasesInDocker(String[] command, Path workDir,
                                                             int timeLimitMs, int memoryLimitKb,
                                                             int caseCount) {
        List<Map<String, Object>> results = new ArrayList<>();
        for (int i = 0; i < caseCount; i++) {
            Map<String, Object> r = new LinkedHashMap<>();
            r.put("exitCode", -1);
            r.put("stdout", "");
            r.put("stderr", "");
            r.put("timeUsed", 0);
            r.put("memoryUsed", 0L);
            r.put("tle", false);
            r.put("mle", false);
            r.put("outputFileReadable", false);
            results.add(r);
        }

        String containerId = null;
        MemorySampler memorySampler = null;
        long startTime = 0L;

        try {
            long memoryLimitMb = Math.max(64, memoryLimitKb / 1024);
            HostConfig hostConfig = HostConfig.newHostConfig()
                    .withMemory(memoryLimitMb * 1024 * 1024)
                    .withMemorySwap(memoryLimitMb * 1024 * 1024)
                    .withNanoCPUs(1_000_000_000L)
                    .withNetworkMode("none")
                    .withPrivileged(false);

            int perCaseTimeoutSeconds = (int) Math.ceil((double) timeLimitMs / 1000) + (int) TIMEOUT_BUFFER;
            int totalTimeoutSeconds = perCaseTimeoutSeconds * Math.max(1, caseCount) + 5;

            CreateContainerResponse container = dockerClient.createContainerCmd(getImageName())
                    .withCmd(command)
                    .withHostConfig(hostConfig)
                    .withWorkingDir(CONTAINER_WORKDIR)
                    .withUser("nobody")
                    .exec();
            containerId = container.getId();

            copyWorkDirToContainer(containerId, workDir);
            dockerClient.startContainerCmd(containerId).exec();
            startTime = System.currentTimeMillis();

            try {
                memorySampler = new MemorySampler(dockerClient, containerId);
                memorySampler.start();
            } catch (Exception e) {
                log.debug("启动容器内存采样失败: {}", e.getMessage());
            }

            boolean completed = dockerClient.waitContainerCmd(containerId)
                    .exec(new ResultCallback.Adapter<>())
                    .awaitCompletion(totalTimeoutSeconds + 5, TimeUnit.SECONDS);

            int wallTime = (int) (System.currentTimeMillis() - startTime);

            int containerExitCode = -1;
            try {
                var inspect = dockerClient.inspectContainerCmd(containerId).exec();
                if (inspect.getState() != null) {
                    Long exitCodeLong = inspect.getState().getExitCodeLong();
                    containerExitCode = exitCodeLong != null ? exitCodeLong.intValue() : -1;
                }
            } catch (Exception e) {
                log.debug("读取容器状态异常: {}", e.getMessage());
            }

            long memUsedKb = memorySampler != null ? memorySampler.awaitPeakKb() : 0L;

            for (int i = 0; i < caseCount; i++) {
                Map<String, Object> r = results.get(i);
                r.put("memoryUsed", memUsedKb);

                String stdout = readFileFromContainer(containerId, CONTAINER_WORKDIR + "/output_" + i + ".txt");
                String stderr = readFileFromContainer(containerId, CONTAINER_WORKDIR + "/error_" + i + ".txt");
                r.put("stdout", stdout != null ? stdout : "");
                r.put("stderr", stderr != null ? stderr : "");
                r.put("outputFileReadable", stdout != null);

                Integer exitCode = readIntFileFromContainer(containerId, CONTAINER_WORKDIR + "/code_" + i + ".txt");
                Integer timeUsed = readIntFileFromContainer(containerId, CONTAINER_WORKDIR + "/time_" + i + ".txt");

                if (exitCode != null) {
                    r.put("exitCode", exitCode);
                } else if (!completed) {
                    r.put("exitCode", 124);
                } else if (containerExitCode == 137) {
                    r.put("exitCode", 137);
                }

                if (timeUsed != null) {
                    r.put("timeUsed", timeUsed);
                } else if (!completed) {
                    r.put("timeUsed", wallTime);
                }

                int finalExitCode = (int) r.get("exitCode");
                int finalTimeUsed = (int) r.get("timeUsed");
                if (finalExitCode == 124 || finalTimeUsed >= timeLimitMs) {
                    r.put("tle", true);
                }
                if (finalExitCode == 137) {
                    r.put("mle", true);
                }
            }

        } catch (Exception e) {
            log.error("Docker 批量判题容器执行异常", e);
            for (Map<String, Object> r : results) {
                r.put("exitCode", -1);
                r.put("stderr", "Container execution error: " + e.getMessage());
            }
        } finally {
            if (memorySampler != null) {
                memorySampler.awaitPeakKb();
            }
            if (containerId != null) {
                try {
                    dockerClient.removeContainerCmd(containerId).withForce(true).exec();
                } catch (Exception ignored) {
                }
            }
        }

        return results;
    }

    private void copyWorkDirToContainer(String containerId, Path workDir) throws IOException {
        ByteArrayOutputStream byteOut = new ByteArrayOutputStream();
        try (TarArchiveOutputStream tarOut = new TarArchiveOutputStream(byteOut)) {
            tarOut.setLongFileMode(TarArchiveOutputStream.LONGFILE_POSIX);
            File[] files = workDir.toFile().listFiles();
            if (files != null) {
                for (File file : files) {
                    if (file.isFile()) {
                        TarArchiveEntry entry = new TarArchiveEntry(file, file.getName());
                        if (isExecutableArtifact(file.getName())) {
                            entry.setMode(0755);
                        }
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
     * Whether a work-dir file must be executable inside the container (e.g. compiled binaries).
     */
    protected boolean isExecutableArtifact(String fileName) {
        return false;
    }

    /**
     * Build the timeout-wrapped command. Every token is shell-quoted so arguments such as a
     * Python {@code -c} script survive the outer {@code /bin/sh -c} wrapper.
     */
    static String[] buildTimeoutCommand(String[] command, int timeoutSeconds) {
        StringBuilder innerCmd = new StringBuilder();
        for (String part : command) {
            if (innerCmd.length() > 0) {
                innerCmd.append(' ');
            }
            innerCmd.append(shellQuote(part));
        }

        String outputPath = CONTAINER_WORKDIR + "/output.txt";
        String errorPath = CONTAINER_WORKDIR + "/error.txt";
        String inputPath = CONTAINER_WORKDIR + "/input.txt";
        String withInput = "timeout " + timeoutSeconds + " " + innerCmd
                + " > " + outputPath + " 2> " + errorPath + " < " + inputPath;
        String withoutInput = "timeout " + timeoutSeconds + " " + innerCmd
                + " > " + outputPath + " 2> " + errorPath;
        String wrapped = "if [ -f " + inputPath + " ]; then " + withInput + "; else " + withoutInput + "; fi";
        return new String[]{"/bin/sh", "-c", wrapped};
    }

    static String shellQuote(String arg) {
        return "'" + arg.replace("'", "'\"'\"'") + "'";
    }

    private String readFileFromContainer(String containerId, String containerPath) {
        try (InputStream inputStream = dockerClient.copyArchiveFromContainerCmd(containerId, containerPath).exec();
             TarArchiveInputStream tarIn = new TarArchiveInputStream(inputStream)) {

            TarArchiveEntry entry = tarIn.getNextTarEntry();
            if (entry != null) {
                return new String(tarIn.readAllBytes(), StandardCharsets.UTF_8);
            }

            log.warn("容器中文件不存在: containerId={}, path={}", containerId, containerPath);
            return null;
        } catch (Exception e) {
            log.warn("读取容器文件失败, containerId={}, path={}, error={}",
                    containerId, containerPath, e.getMessage());
            return null;
        }
    }

    private Integer readIntFileFromContainer(String containerId, String containerPath) {
        String content = readFileFromContainer(containerId, containerPath);
        if (content == null || content.isBlank()) {
            return null;
        }
        try {
            return Integer.valueOf(content.trim());
        } catch (NumberFormatException e) {
            log.debug("容器内文件不是合法整数, path={}, content={}", containerPath, content.trim());
            return null;
        }
    }

    private void writeCodeFile(Path workDir, String code) throws IOException {
        Files.writeString(workDir.resolve(getSourceFileName()),
                code != null ? code : "", StandardCharsets.UTF_8);
    }

    protected void writeInputFile(Path workDir, String input) throws IOException {
        writeInputFile(workDir, 0, input);
    }

    private void writeInputFile(Path workDir, int index, String input) throws IOException {
        Files.writeString(workDir.resolve("input_" + index + ".txt"),
                input != null ? input : "", StandardCharsets.UTF_8);
    }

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

    private void copyContainerOutputToTemp(String containerId, Path workDir) {
        try (InputStream in = dockerClient.copyArchiveFromContainerCmd(containerId, "/judge").exec();
             TarArchiveInputStream tarIn = new TarArchiveInputStream(in)) {

            TarArchiveEntry entry;
            while ((entry = tarIn.getNextTarEntry()) != null) {
                String name = entry.getName();
                int slash = name.indexOf('/');
                if (slash >= 0) name = name.substring(slash + 1);
                if (name.isEmpty()) continue;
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
     * Polls docker stats while the container runs and keeps the peak memory usage.
     * Polling is bounded so fast test cases do not pay a fixed stats latency.
     */
    private static class MemorySampler {
        private final DockerClient dockerClient;
        private final String containerId;
        private final AtomicLong peakBytes = new AtomicLong();
        private final Thread thread;

        MemorySampler(DockerClient dockerClient, String containerId) {
            this.dockerClient = dockerClient;
            this.containerId = containerId;
            this.thread = new Thread(this::run, "judge-memory-sampler-" + containerId);
            this.thread.setDaemon(true);
        }

        void start() {
            thread.start();
        }

        long awaitPeakKb() {
            thread.interrupt();
            try {
                thread.join(500);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            return peakBytes.get() / 1024;
        }

        private void run() {
            while (!Thread.currentThread().isInterrupted()) {
                sampleOnce();
                try {
                    Thread.sleep(150);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }
        }

        private void sampleOnce() {
            CountDownLatch latch = new CountDownLatch(1);
            ResultCallback<Statistics> callback = new ResultCallback.Adapter<Statistics>() {
                @Override
                public void onNext(Statistics statistics) {
                    if (statistics != null && statistics.getMemoryStats() != null) {
                        Long usage = statistics.getMemoryStats().getUsage();
                        if (usage != null) {
                            peakBytes.accumulateAndGet(usage, Math::max);
                        }
                        Long maxUsage = statistics.getMemoryStats().getMaxUsage();
                        if (maxUsage != null) {
                            peakBytes.accumulateAndGet(maxUsage, Math::max);
                        }
                    }
                }

                @Override
                public void onError(Throwable throwable) {
                    latch.countDown();
                }

                @Override
                public void onComplete() {
                    latch.countDown();
                }
            };
            try {
                dockerClient.statsCmd(containerId).withNoStream(true).exec(callback);
                if (!latch.await(500, TimeUnit.MILLISECONDS)) {
                    log.debug("docker stats sample timed out, containerId={}", containerId);
                }
            } catch (Exception e) {
                log.debug("docker stats sample failed, containerId={}, error={}",
                        containerId, e.getMessage());
            } finally {
                try {
                    callback.close();
                } catch (IOException ignored) {
                }
            }
        }
    }
}
