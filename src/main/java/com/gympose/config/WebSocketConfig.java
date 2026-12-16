package com.gympose.config;

import com.gympose.pose.PoseWebSocketHandler;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

/**
 * Bật WebSocket và khai báo địa chỉ /ws/pose để trình duyệt kết nối vào.
 */
@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {

    private final PoseWebSocketHandler poseHandler;

    public WebSocketConfig(PoseWebSocketHandler poseHandler) {
        this.poseHandler = poseHandler;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        // Tin nhắn gửi tới ws://localhost:8080/ws/pose sẽ do poseHandler xử lý
        registry.addHandler(poseHandler, "/ws/pose");
    }
}
