package com.example.judge.sandbox;

import com.github.dockerjava.api.DockerClient;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class DockerSandboxTest {

    @Mock
    private DockerClient dockerClient;

    @Test
    void testJavaSandbox_CorrectImageAndFile() {
        JavaSandbox sandbox = new JavaSandbox(dockerClient);

        assertEquals("Main.java", sandbox.getSourceFileName());
        assertEquals("openjdk:17-slim", sandbox.getImageName());

        Path dummyPath = Path.of("/tmp/dummy");
        String[] compileCmd = sandbox.getCompileCommand(dummyPath);
        assertNotNull(compileCmd);
        assertEquals("javac", compileCmd[0]);
        assertEquals("Main.java", compileCmd[1]);

        String[] execCmd = sandbox.getExecuteCommand(256 * 1024);
        assertEquals("java", execCmd[0]);
    }

    @Test
    void testCppSandbox_CorrectImageAndFile() {
        CppSandbox sandbox = new CppSandbox(dockerClient);

        assertEquals("main.cpp", sandbox.getSourceFileName());
        assertEquals("gcc:11", sandbox.getImageName());

        Path dummyPath = Path.of("/tmp/dummy");
        String[] compileCmd = sandbox.getCompileCommand(dummyPath);
        assertNotNull(compileCmd);
        assertEquals("g++", compileCmd[0]);

        String[] execCmd = sandbox.getExecuteCommand(256 * 1024);
        assertEquals("./main", execCmd[0]);
    }

    @Test
    void testPythonSandbox_NoCompile() {
        PythonSandbox sandbox = new PythonSandbox(dockerClient);

        assertEquals("main.py", sandbox.getSourceFileName());
        assertEquals("python:3.10-slim", sandbox.getImageName());

        Path dummyPath = Path.of("/tmp/dummy");
        assertNull(sandbox.getCompileCommand(dummyPath));

        String[] execCmd = sandbox.getExecuteCommand(256 * 1024);
        assertEquals("python3", execCmd[0]);
    }

    @Test
    void testJavaSandbox_CompileCommandStructure() {
        JavaSandbox sandbox = new JavaSandbox(dockerClient);
        String[] cmd = sandbox.getCompileCommand(Path.of("/tmp"));

        assertEquals(2, cmd.length);
        assertEquals("javac", cmd[0]);
        assertEquals("Main.java", cmd[1]);
    }

    @Test
    void testCppSandbox_CompileCommandWithFlags() {
        CppSandbox sandbox = new CppSandbox(dockerClient);
        String[] cmd = sandbox.getCompileCommand(Path.of("/tmp"));

        assertEquals(6, cmd.length);
        assertEquals("g++", cmd[0]);
        assertEquals("-O2", cmd[1]);
        assertEquals("-std=c++17", cmd[2]);
        assertEquals("-o", cmd[3]);
        assertEquals("main", cmd[4]);
        assertEquals("main.cpp", cmd[5]);
    }
}
