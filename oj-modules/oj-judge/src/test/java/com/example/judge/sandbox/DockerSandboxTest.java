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
        assertEquals("oj-judge-java", sandbox.getImageName());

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
        assertEquals("oj-judge-cpp", sandbox.getImageName());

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
        assertEquals("oj-judge-python", sandbox.getImageName());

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

    @Test
    void testCppSandbox_MarksCompiledBinaryExecutable() {
        CppSandbox sandbox = new CppSandbox(dockerClient);

        assertTrue(sandbox.isExecutableArtifact("main"));
        assertFalse(sandbox.isExecutableArtifact("main.cpp"));
        assertFalse(sandbox.isExecutableArtifact("input.txt"));
    }

    @Test
    void testPythonSandbox_AppliesMemoryFloor() {
        PythonSandbox sandbox = new PythonSandbox(dockerClient);

        String[] execCmd = sandbox.getExecuteCommand(16 * 1024);
        String script = execCmd[3];
        assertTrue(script.contains("67108864"), "memory floor should be 64MB");
    }

    @Test
    void testPythonCommandIsShellQuoted() {
        PythonSandbox sandbox = new PythonSandbox(dockerClient);
        String[] execCmd = sandbox.getExecuteCommand(256 * 1024);
        String[] wrapped = DockerSandbox.buildTimeoutCommand(execCmd, 3);

        assertEquals("/bin/sh", wrapped[0]);
        assertEquals("-c", wrapped[1]);

        String shell = wrapped[2];
        assertTrue(shell.contains("'python3'"));
        assertTrue(shell.contains("'-B'"));
        assertTrue(shell.contains("'-c'"));

        int scriptStart = shell.indexOf("'import resource;");
        assertTrue(scriptStart >= 0, "python -c script must be a single shell-quoted argument");
        assertTrue(shell.indexOf("resource.setrlimit") > scriptStart);
        int execStart = shell.indexOf("exec(open(");
        assertTrue(execStart > scriptStart);
        assertTrue(shell.contains("main.py"));
        assertTrue(shell.indexOf("> /judge/output.txt") > execStart);
    }

    @Test
    void testTimeoutCommand_UsesInputRedirectAndQuotes() {
        String[] wrapped = DockerSandbox.buildTimeoutCommand(new String[]{"./main"}, 3);

        assertEquals("/bin/sh", wrapped[0]);
        assertEquals("-c", wrapped[1]);
        assertEquals(
                "if [ -f /judge/input.txt ]; then timeout 3 './main' > /judge/output.txt "
                        + "2> /judge/error.txt < /judge/input.txt; else timeout 3 './main' "
                        + "> /judge/output.txt 2> /judge/error.txt; fi",
                wrapped[2]);
    }

    @Test
    void testShellQuoteEscapesSingleQuotes() {
        assertEquals("'a b'", DockerSandbox.shellQuote("a b"));
        assertEquals("'a'\"'\"'b'", DockerSandbox.shellQuote("a'b"));
    }

    @Test
    void testCppBatchCommandRunsAllCases() {
        CppSandbox sandbox = new CppSandbox(dockerClient);
        String[] cmd = sandbox.getBatchExecuteCommand(2000, 262144, 3);

        assertEquals("/bin/sh", cmd[0]);
        String script = cmd[2];
        assertTrue(script.startsWith("set +e"));
        assertTrue(script.contains("timeout 3 './main'"));
        assertTrue(script.contains("/judge/input_0.txt"));
        assertTrue(script.contains("/judge/output_2.txt"));
        assertTrue(script.contains("/judge/code_1.txt"));
        assertTrue(script.contains("/judge/time_0.txt"));
        assertTrue(script.contains("start=$(date +%s%N)"));
        assertTrue(script.contains("echo $(((end-start)/1000000))"));
    }

    @Test
    void testPythonBatchCommandKeepsScriptQuoted() {
        PythonSandbox sandbox = new PythonSandbox(dockerClient);
        String[] cmd = sandbox.getBatchExecuteCommand(2000, 262144, 2);

        String script = cmd[2];
        assertTrue(script.contains("'python3' '-B' '-c'"));
        assertTrue(script.contains("'import resource;"));
        assertTrue(script.contains("exec(open("));
        assertTrue(script.contains("input_1.txt"));
        assertTrue(script.contains("output_1.txt"));
    }
}
