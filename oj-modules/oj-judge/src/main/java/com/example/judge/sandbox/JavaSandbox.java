package com.example.judge.sandbox;

import com.github.dockerjava.api.DockerClient;

import java.nio.file.Path;

/**
 * Java 判题沙箱（基于 openjdk:17-slim 镜像）
 */
public class JavaSandbox extends DockerSandbox {

    private static final String IMAGE = "openjdk:17-slim";
    private static final String SOURCE_FILE = "Main.java";

    public JavaSandbox(DockerClient dockerClient) {
        super(dockerClient);
    }

    @Override
    protected String[] getCompileCommand(Path workDir) {
        return new String[]{"javac", "Main.java"};
    }

    @Override
    protected String[] getExecuteCommand(int memoryLimitKb) {
        int memoryLimitMb = Math.max(16, memoryLimitKb / 1024);
        return new String[]{"java", "-Xmx" + memoryLimitMb + "m", "Main"};
    }

    @Override
    protected String getSourceFileName() {
        return SOURCE_FILE;
    }

    @Override
    protected String getImageName() {
        return IMAGE;
    }
}
