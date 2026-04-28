package com.example.judge.ws;

import com.example.common.security.util.JwtUtil;
import com.example.judge.entity.Submission;
import com.example.judge.mapper.SubmissionMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.net.URI;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArraySet;

/**
 * 判题结果 WebSocket 推送 Handler
 * <p>
 * 每个 submissionId 对应一组 WebSocket 连接，判题完成后推送结果。
 */
@Component
public class JudgeWebSocketHandler extends TextWebSocketHandler {

    private static final Logger log = LoggerFactory.getLogger(JudgeWebSocketHandler.class);

    /** submissionId -> WebSocket 连接集合 */
    private final ConcurrentHashMap<String, Set<WebSocketSession>> sessions = new ConcurrentHashMap<>();

    /** sessionId -> submissionId 反向映射（用于断连时清理） */
    private final ConcurrentHashMap<String, String> sessionSubmissionMap = new ConcurrentHashMap<>();

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private SubmissionMapper submissionMapper;

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        URI uri = session.getUri();
        if (uri == null) {
            session.close(CloseStatus.BAD_DATA);
            return;
        }

        // 从 URI 提取 submissionId（路径格式: /ws/judge/{submissionId}）
        String path = uri.getPath();
        String[] segments = path.split("/");
        String submissionId = segments.length > 0 ? segments[segments.length - 1] : null;

        if (submissionId == null || submissionId.isEmpty()) {
            log.warn("WebSocket 连接缺少 submissionId, sessionId={}", session.getId());
            session.close(CloseStatus.BAD_DATA);
            return;
        }

        // 从查询参数提取 token 并验证 JWT
        String query = uri.getQuery();
        String token = extractQueryParam(query, "token");
        if (token == null || !JwtUtil.validateToken(token)) {
            log.warn("WebSocket 连接 JWT 验证失败, submissionId={}", submissionId);
            session.close(CloseStatus.POLICY_VIOLATION);
            return;
        }

        // 校验用户是否为该 submission 的提交者（防止跨用户数据泄露）
        String tokenUserId = JwtUtil.getUserId(token);
        Submission submission = submissionMapper.selectById(submissionId);
        if (submission == null) {
            log.warn("WebSocket 连接目标 submission 不存在, submissionId={}", submissionId);
            session.close(new CloseStatus(CloseStatus.SERVER_ERROR.getCode(), "Submission not found"));
            return;
        }
        if (!tokenUserId.equals(submission.getUserId())) {
            log.warn("WebSocket 连接用户归属校验失败: token user={}, submission owner={}, submissionId={}",
                    tokenUserId, submission.getUserId(), submissionId);
            session.close(CloseStatus.POLICY_VIOLATION);
            return;
        }

        // 维护连接池：限制单用户单连接（per submissionId)
        Set<WebSocketSession> subsSessions = sessions.computeIfAbsent(submissionId,
                k -> new CopyOnWriteArraySet<>());

        // 移除该 session 之前关联的旧 submissionId（如果存在）
        String oldSubId = sessionSubmissionMap.get(session.getId());
        if (oldSubId != null && !oldSubId.equals(submissionId)) {
            Set<WebSocketSession> oldSessions = sessions.get(oldSubId);
            if (oldSessions != null) {
                oldSessions.remove(session);
                if (oldSessions.isEmpty()) {
                    sessions.remove(oldSubId);
                }
            }
        }

        subsSessions.add(session);
        sessionSubmissionMap.put(session.getId(), submissionId);

        log.info("WebSocket 连接建立, submissionId={}, sessionId={}, connections={}",
                submissionId, session.getId(), subsSessions.size());
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        String payload = message.getPayload();
        // 心跳处理
        if ("PING".equalsIgnoreCase(payload)) {
            session.sendMessage(new TextMessage("PONG"));
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
        String submissionId = sessionSubmissionMap.remove(session.getId());
        if (submissionId != null) {
            Set<WebSocketSession> subsSessions = sessions.get(submissionId);
            if (subsSessions != null) {
                subsSessions.remove(session);
                if (subsSessions.isEmpty()) {
                    sessions.remove(submissionId);
                }
            }
        }
        log.info("WebSocket 连接关闭, sessionId={}, submissionId={}, status={}",
                session.getId(), submissionId, status);
    }

    /**
     * 推送判题结果到指定 submissionId 的所有连接
     *
     * @param submissionId 提交 ID
     * @param result       判题结果（Map 类型，将被序列化为 JSON）
     */
    public void sendJudgeResult(String submissionId, Map<String, Object> result) {
        Set<WebSocketSession> subsSessions = sessions.get(submissionId);
        if (subsSessions == null || subsSessions.isEmpty()) {
            log.debug("无 WebSocket 连接等待判题结果, submissionId={}", submissionId);
            return;
        }

        try {
            String json = objectMapper.writeValueAsString(result);
            TextMessage msg = new TextMessage(json);

            for (WebSocketSession session : subsSessions) {
                if (session.isOpen()) {
                    try {
                        synchronized (session) {
                            session.sendMessage(msg);
                        }
                    } catch (Exception e) {
                        log.error("WebSocket 推送失败, sessionId={}, submissionId={}",
                                session.getId(), submissionId, e);
                    }
                }
            }

            log.info("WebSocket 判题结果已推送, submissionId={}, connections={}",
                    submissionId, subsSessions.size());
        } catch (Exception e) {
            log.error("WebSocket 序列化/推送异常, submissionId={}", submissionId, e);
        }
    }

    /**
     * 从查询字符串中提取参数值
     */
    private String extractQueryParam(String query, String paramName) {
        if (query == null || query.isEmpty()) {
            return null;
        }
        String[] pairs = query.split("&");
        for (String pair : pairs) {
            String[] kv = pair.split("=", 2);
            if (kv.length == 2 && paramName.equals(kv[0])) {
                return kv[1];
            }
        }
        return null;
    }
}
