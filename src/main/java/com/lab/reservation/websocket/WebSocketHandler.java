package com.lab.reservation.websocket;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Component
public class WebSocketHandler extends TextWebSocketHandler {

    private static final Logger logger = LoggerFactory.getLogger(WebSocketHandler.class);
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Autowired
    private WebSocketSessionManager sessionManager;

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        String username = (String) session.getAttributes().get("username");
        sessionManager.addSession(username, session);

        sendWelcomeMessage(session, username);
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        String username = (String) session.getAttributes().get("username");
        logger.debug("收到用户 {} 的消息: {}", username, message.getPayload());

        try {
            JSONObject json = JSON.parseObject(message.getPayload());
            String type = json.getString("type");

            if ("heartbeat".equals(type)) {
                sendHeartbeatResponse(session);
            } else if ("ping".equals(type)) {
                sendPong(session);
            }
        } catch (Exception e) {
            logger.error("处理 WebSocket 消息失败", e);
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
        sessionManager.removeSession(session);
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) throws Exception {
        logger.error("WebSocket 传输错误", exception);
        sessionManager.removeSession(session);
        if (session.isOpen()) {
            session.close();
        }
    }

    private void sendWelcomeMessage(WebSocketSession session, String username) throws IOException {
        JSONObject message = new JSONObject();
        message.put("type", "welcome");
        message.put("message", "欢迎使用实验室预约系统实时通知");
        message.put("username", username);
        message.put("timestamp", LocalDateTime.now().format(FORMATTER));

        sendMessage(session, message);
    }

    private void sendHeartbeatResponse(WebSocketSession session) throws IOException {
        JSONObject message = new JSONObject();
        message.put("type", "heartbeat");
        message.put("message", "pong");
        message.put("timestamp", LocalDateTime.now().format(FORMATTER));

        sendMessage(session, message);
    }

    private void sendPong(WebSocketSession session) throws IOException {
        JSONObject message = new JSONObject();
        message.put("type", "pong");
        message.put("timestamp", LocalDateTime.now().format(FORMATTER));

        sendMessage(session, message);
    }

    private void sendMessage(WebSocketSession session, JSONObject message) throws IOException {
        if (session.isOpen()) {
            synchronized (session) {
                session.sendMessage(new TextMessage(JSON.toJSONString(message)));
            }
        }
    }
}
