package com.example.judge.sandbox;

import com.github.dockerjava.api.DockerClient;

import java.nio.file.Path;

/**
 * C++ 判题沙箱（基于 gcc:11 镜像）
 */
public class CppSandbox extends DockerSandbox {

    private static final String IMAGE = "oj-judge-cpp";
    private static final String SOURCE_FILE = "main.cpp";

    public CppSandbox(DockerClient dockerClient) {
        super(dockerClient);
    }

    @Override
    protected String[] getCompileCommand(Path workDir) {
        return new String[]{"g++", "-O2", "-std=c++17", "-o", "main", "main.cpp"};
    }

    @Override
    protected String[] getExecuteCommand(int memoryLimitKb) {
        return new String[]{"./main"};
    }

    @Override
    protected boolean isExecutableArtifact(String fileName) {
        return "main".equals(fileName);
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
