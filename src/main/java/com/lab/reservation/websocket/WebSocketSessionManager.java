package com.lab.reservation.websocket;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketSession;

import java.util.concurrent.ConcurrentHashMap;

@Component
public class WebSocketSessionManager {

    private static final Logger logger = LoggerFactory.getLogger(WebSocketSessionManager.class);

    private final ConcurrentHashMap<String, WebSocketSession> userSessions = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, String> sessionToUser = new ConcurrentHashMap<>();

    public void addSession(String username, WebSocketSession session) {
        userSessions.put(username, session);
        sessionToUser.put(session.getId(), username);
        logger.info("用户 {} 已连接 WebSocket, 会话ID: {}", username, session.getId());
    }

    public void removeSession(WebSocketSession session) {
        String username = sessionToUser.remove(session.getId());
        if (username != null) {
            userSessions.remove(username);
            logger.info("用户 {} 已断开 WebSocket 连接", username);
        }
    }

    public WebSocketSession getSession(String username) {
        return userSessions.get(username);
    }

    public boolean isUserConnected(String username) {
        return userSessions.containsKey(username);
    }

    public int getOnlineUserCount() {
        return userSessions.size();
    }

    public ConcurrentHashMap<String, WebSocketSession> getAllSessions() {
        return userSessions;
    }
}
