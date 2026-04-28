package com.lab.reservation.websocket;

import com.lab.reservation.security.JwtTokenUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;

import java.util.Map;

@Component
public class WebSocketAuthInterceptor implements HandshakeInterceptor {

    private static final Logger logger = LoggerFactory.getLogger(WebSocketAuthInterceptor.class);

    @Autowired
    private JwtTokenUtil jwtTokenUtil;

    @Override
    public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response,
                                    WebSocketHandler wsHandler, Map<String, Object> attributes) throws Exception {
        if (request instanceof ServletServerHttpRequest) {
            String token = extractToken((ServletServerHttpRequest) request);

            if (token == null || token.isEmpty()) {
                logger.warn("WebSocket 连接未提供 Token");
                return false;
            }

            try {
                String username = jwtTokenUtil.extractUsername(token);
                if (jwtTokenUtil.validateToken(token, username)) {
                    attributes.put("username", username);
                    logger.info("WebSocket 用户 {} 认证成功", username);
                    return true;
                }
            } catch (Exception e) {
                logger.error("WebSocket Token 验证失败", e);
            }
        }

        return false;
    }

    @Override
    public void afterHandshake(ServerHttpRequest request, ServerHttpResponse response,
                                WebSocketHandler wsHandler, Exception exception) {
        if (exception != null) {
            logger.error("WebSocket 握手异常", exception);
        }
    }

    private String extractToken(ServletServerHttpRequest request) {
        String token = request.getServletRequest().getParameter("token");
        if (StringUtils.hasText(token)) {
            return token;
        }

        String authorization = request.getServletRequest().getHeader("Authorization");
        if (StringUtils.hasText(authorization) && authorization.startsWith("Bearer ")) {
            return authorization.substring(7);
        }

        return null;
    }
}
