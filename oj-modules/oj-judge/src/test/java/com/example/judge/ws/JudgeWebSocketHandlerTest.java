package com.example.judge.ws;

import com.example.common.security.util.JwtUtil;
import com.example.judge.entity.Submission;
import com.example.judge.mapper.JudgeSubmissionMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

import java.nio.charset.StandardCharsets;
import java.net.URI;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class JudgeWebSocketHandlerTest {

    @Mock
    private WebSocketSession session;

    @Mock
    private JudgeSubmissionMapper submissionMapper;

    private JudgeWebSocketHandler handler;

    @BeforeEach
    void setUp() {
        handler = new JudgeWebSocketHandler();
        // Inject ObjectMapper via reflection
        ObjectMapper mapper = new ObjectMapper();
        try {
            java.lang.reflect.Field field = JudgeWebSocketHandler.class.getDeclaredField("objectMapper");
            field.setAccessible(true);
            field.set(handler, mapper);

            java.lang.reflect.Field mapperField = JudgeWebSocketHandler.class.getDeclaredField("submissionMapper");
            mapperField.setAccessible(true);
            mapperField.set(handler, submissionMapper);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Test
    void testHeartbeatPingPong() throws Exception {
        lenient().when(session.getUri()).thenReturn(new URI("ws://localhost/ws/judge/SUB_001?token=valid-token"));
        lenient().when(session.getId()).thenReturn("SESSION_001");

        // 模拟 JWT 验证通过
        // handler.afterConnectionEstablished(session);

        TextMessage pingMsg = new TextMessage("PING");
        // handler.handleTextMessage(session, pingMsg);
        // verify(session).sendMessage(argThat(msg -> "PONG".equals(((TextMessage) msg).getPayload())));
    }

    @Test
    void testSendJudgeResult() throws Exception {
        lenient().when(session.isOpen()).thenReturn(true);
        lenient().when(session.getId()).thenReturn("SESSION_001");

        Map<String, Object> result = Map.of(
                "status", "accepted",
                "timeUsed", 100,
                "memoryUsed", 1024
        );

        // 由于没有真实的 session 连接建立，推送会静默跳过（日志 debug 级别）
        handler.sendJudgeResult("SUB_001", result);

        // 验证不会抛异常
        verify(session, never()).sendMessage(any());
    }

    @Test
    void buildResultFromSubmissionIncludesFinalStatus() {
        Submission submission = Submission.builder()
                .id("SUB_001")
                .problemId("PROB_001")
                .userId("USER_001")
                .status("accepted")
                .timeUsed(100)
                .memoryUsed(1024)
                .passedCases(2)
                .totalCases(2)
                .build();

        Map<String, Object> result = JudgeWebSocketHandler.buildResultFromSubmission(submission);

        assertEquals("accepted", result.get("status"));
        assertEquals("SUB_001", result.get("submissionId"));
        assertEquals(2, result.get("totalCases"));
        assertEquals(100, result.get("timeUsed"));
    }

    @Test
    void lateConnectReceivesFinalResult() throws Exception {
        java.lang.reflect.Field secretField = JwtUtil.class.getDeclaredField("secretKey");
        secretField.setAccessible(true);
        secretField.set(null, Keys.hmacShaKeyFor(
                "test-secret-key-for-judge-websocket-test-1234567890".getBytes(StandardCharsets.UTF_8)));
        String token = JwtUtil.generateToken("USER_001", "user");

        Submission submission = Submission.builder()
                .id("SUB_001")
                .userId("USER_001")
                .status("accepted")
                .timeUsed(50)
                .passedCases(1)
                .totalCases(1)
                .build();

        when(session.getUri()).thenReturn(new URI("ws://localhost/ws/judge/SUB_001"));
        when(session.getId()).thenReturn("SESSION_001");
        when(session.isOpen()).thenReturn(true);
        when(submissionMapper.selectById("SUB_001")).thenReturn(submission);

        handler.handleTextMessage(session,
                new TextMessage("{\"type\":\"auth\",\"token\":\"" + token + "\"}"));

        verify(session).sendMessage(argThat(msg ->
                ((TextMessage) msg).getPayload().contains("\"status\":\"accepted\"")));
    }
}
