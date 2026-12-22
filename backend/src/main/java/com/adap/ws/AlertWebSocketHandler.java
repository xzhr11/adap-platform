package com.adap.ws;

import com.adap.common.JwtUtil;
import com.adap.config.AppProperties;
import com.adap.dto.AlertMessage;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.net.URI;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 实时预警推送端点（/ws/alerts?token=xxx）
 *
 * 设计要点：
 * 1. 握手阶段用登录令牌鉴权，令牌无效直接拒绝，避免匿名连接；
 * 2. 连接上只记录 userId 与角色，不做任何数据库操作；
 * 3. 推送时按角色过滤：管理员接收全部预警，操作员只接收自己提交任务的预警；
 * 4. 客户端每 25 秒发一次 PING，服务端回 PONG，用于探测断线并触发前端重连。
 */
@Slf4j
@Component
public class AlertWebSocketHandler extends TextWebSocketHandler {

    private final AppProperties properties;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final Map<String, Client> clients = new ConcurrentHashMap<>();

    public AlertWebSocketHandler(AppProperties properties) {
        this.properties = properties;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        String token = tokenOf(session);
        Map<String, Object> payload = JwtUtil.parse(token, properties.getJwtSecret());
        if (payload == null || isExpired(payload)) {
            sendText(session, "{\"type\":\"ERROR\",\"message\":\"登录状态已失效\"}");
            close(session, CloseStatus.NOT_ACCEPTABLE.withReason("登录状态已失效"));
            return;
        }

        Long userId = toLong(payload.get("uid"));
        String username = String.valueOf(payload.get("username"));
        String role = String.valueOf(payload.get("role"));
        clients.put(session.getId(), new Client(session, userId, username, role));
        log.info("实时预警连接建立：{}（{}），当前在线 {} 个", username, role, clients.size());

        Map<String, Object> welcome = new LinkedHashMap<>();
        welcome.put("type", "WELCOME");
        welcome.put("online", clients.size());
        sendJson(session, welcome);
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) {
        if ("PING".equalsIgnoreCase(message.getPayload())) {
            sendText(session, "{\"type\":\"PONG\"}");
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        Client removed = clients.remove(session.getId());
        if (removed != null) {
            log.info("实时预警连接关闭：{}，当前在线 {} 个", removed.username, clients.size());
        }
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) {
        log.warn("实时预警连接异常：{}", exception == null ? "unknown" : exception.getMessage());
        clients.remove(session.getId());
    }

    /**
     * 推送一条预警：管理员全收，操作员只收自己任务产生的预警
     */
    public void push(AlertMessage alert, Long ownerUserId) {
        if (clients.isEmpty()) {
            return;
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("type", "ALERT");
        body.put("data", alert);
        String json;
        try {
            json = objectMapper.writeValueAsString(body);
        } catch (Exception e) {
            log.warn("预警消息序列化失败", e);
            return;
        }
        clients.values().forEach(client -> {
            boolean admin = "ADMIN".equals(client.role);
            if (admin || (ownerUserId != null && ownerUserId.equals(client.userId))) {
                sendText(client.session, json);
            }
        });
    }

    /**
     * 当前在线连接数（用于健康检查与页面显示）
     */
    public int onlineCount() {
        return clients.size();
    }

    private void sendJson(WebSocketSession session, Object body) {
        try {
            sendText(session, objectMapper.writeValueAsString(body));
        } catch (Exception e) {
            log.warn("消息发送失败", e);
        }
    }

    private void sendText(WebSocketSession session, String text) {
        if (session == null || !session.isOpen()) {
            return;
        }
        try {
            // WebSocketSession 不是线程安全的，多线程推送时串行发送
            synchronized (session) {
                session.sendMessage(new TextMessage(text));
            }
        } catch (Exception e) {
            log.debug("推送失败，连接可能已断开：{}", e.getMessage());
        }
    }

    private void close(WebSocketSession session, CloseStatus status) {
        try {
            if (session.isOpen()) {
                session.close(status);
            }
        } catch (Exception ignored) {
            // 关闭失败无需处理
        }
    }

    private String tokenOf(WebSocketSession session) {
        URI uri = session.getUri();
        if (uri == null || uri.getQuery() == null) {
            return null;
        }
        for (String pair : uri.getQuery().split("&")) {
            int idx = pair.indexOf('=');
            if (idx > 0 && "token".equals(pair.substring(0, idx))) {
                return pair.substring(idx + 1);
            }
        }
        return null;
    }

    private boolean isExpired(Map<String, Object> payload) {
        Object exp = payload.get("exp");
        if (exp == null) {
            return false;
        }
        return toLong(exp) * 1000 < System.currentTimeMillis();
    }

    private Long toLong(Object value) {
        if (value instanceof Number) {
            return ((Number) value).longValue();
        }
        try {
            return value == null ? null : Long.valueOf(String.valueOf(value));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static class Client {
        private final WebSocketSession session;
        private final Long userId;
        private final String username;
        private final String role;

        private Client(WebSocketSession session, Long userId, String username, String role) {
            this.session = session;
            this.userId = userId;
            this.username = username;
            this.role = role;
        }
    }
}
