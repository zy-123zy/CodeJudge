package com.example.judge.sandbox;

import com.github.dockerjava.api.DockerClient;

import java.nio.file.Path;

/**
 * Python 判题沙箱（基于 python:3.10-slim 镜像）
 */
public class PythonSandbox extends DockerSandbox {

    private static final String IMAGE = "oj-judge-python";
    private static final String SOURCE_FILE = "main.py";

    public PythonSandbox(DockerClient dockerClient) {
        super(dockerClient);
    }

    @Override
    protected String[] getCompileCommand(Path workDir) {
        // Python 无需编译
        return null;
    }

    @Override
    protected String[] getExecuteCommand(int memoryLimitKb) {
        long memoryLimitBytes = (long) Math.max(64 * 1024, memoryLimitKb) * 1024;
        return new String[]{"python3", "-B", "-c",
                "import resource; "
                + "resource.setrlimit(resource.RLIMIT_AS, (" + memoryLimitBytes + ", " + memoryLimitBytes + ")); "
                + "exec(open('main.py').read())"};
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
