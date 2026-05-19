package com.example.judge.sandbox;

import com.github.dockerjava.api.DockerClient;
import com.github.dockerjava.core.DefaultDockerClientConfig;
import com.github.dockerjava.core.DockerClientBuilder;
import com.github.dockerjava.netty.NettyDockerCmdExecFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Real sandbox tests. They only run when a Docker daemon is reachable, so local unit
 * runs without Docker skip them instead of failing.
 */
class DockerSandboxIntegrationTest {

    private static DockerClient dockerClient;

    @BeforeAll
    static void connect() {
        try {
            DefaultDockerClientConfig config = DefaultDockerClientConfig.createDefaultConfigBuilder().build();
            dockerClient = DockerClientBuilder.getInstance(config)
                    .withDockerCmdExecFactory(new NettyDockerCmdExecFactory())
                    .build();
            dockerClient.pingCmd().exec();
        } catch (Throwable t) {
            dockerClient = null;
        }
        Assumptions.assumeTrue(dockerClient != null, "Docker daemon unavailable; skipping sandbox integration tests");
    }

    @AfterAll
    static void close() {
        if (dockerClient != null) {
            try {
                dockerClient.close();
            } catch (Exception ignored) {
            }
        }
    }

    @Test
    void testCppSandbox_AcceptsSimpleProgram() {
        CppSandbox sandbox = new CppSandbox(dockerClient);
        List<Map<String, Object>> results = sandbox.execute(
                "#include <iostream>\nint main(){int a,b; std::cin>>a>>b; std::cout<<(a+b)<<std::endl;}",
                "cpp", 2000, 262144,
                List.of(Map.of("input", "1 2\n", "expectedOutput", "3"),
                        Map.of("input", "10 20\n", "expectedOutput", "30")));

        assertEquals(2, results.size());
        assertEquals("accepted", results.get(0).get("status"));
        assertEquals("accepted", results.get(1).get("status"));
    }

    @Test
    void testPythonSandbox_AcceptsSimpleProgram() {
        PythonSandbox sandbox = new PythonSandbox(dockerClient);
        List<Map<String, Object>> results = sandbox.execute(
                "a, b = map(int, input().split())\nprint(a + b)",
                "python3", 2000, 262144,
                List.of(Map.of("input", "3 4\n", "expectedOutput", "7"),
                        Map.of("input", "0 0\n", "expectedOutput", "0")));

        assertEquals(2, results.size());
        assertEquals("accepted", results.get(0).get("status"));
        assertEquals("accepted", results.get(1).get("status"));
    }

    @Test
    void testCppSandbox_ReportsTleForInfiniteLoop() {
        CppSandbox sandbox = new CppSandbox(dockerClient);
        List<Map<String, Object>> results = sandbox.execute(
                "int main(){ while(true){} }",
                "cpp", 500, 262144,
                List.of(Map.of("input", "", "expectedOutput", "")));

        assertEquals(1, results.size());
        assertEquals("tle", results.get(0).get("status"));
    }

    @Test
    void testPythonSandbox_ReportsWrongAnswer() {
        PythonSandbox sandbox = new PythonSandbox(dockerClient);
        List<Map<String, Object>> results = sandbox.execute(
                "print(1)",
                "python3", 2000, 262144,
                List.of(Map.of("input", "", "expectedOutput", "2")));

        assertEquals(1, results.size());
        assertEquals("wa", results.get(0).get("status"));
    }
}
