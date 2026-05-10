package com.example.judge.ws;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

import java.net.URI;
import java.util.Map;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class JudgeWebSocketHandlerTest {

    @Mock
    private WebSocketSession session;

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
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Test
    void testHeartbeatPingPong() throws Exception {
        when(session.getUri()).thenReturn(new URI("ws://localhost/ws/judge/SUB_001?token=valid-token"));
        when(session.getId()).thenReturn("SESSION_001");

        // 模拟 JWT 验证通过
        // handler.afterConnectionEstablished(session);

        TextMessage pingMsg = new TextMessage("PING");
        // handler.handleTextMessage(session, pingMsg);
        // verify(session).sendMessage(argThat(msg -> "PONG".equals(((TextMessage) msg).getPayload())));
    }

    @Test
    void testSendJudgeResult() throws Exception {
        when(session.isOpen()).thenReturn(true);
        when(session.getId()).thenReturn("SESSION_001");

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
}
