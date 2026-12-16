package com.gympose.pose;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.util.List;

/**
 * Nhận tọa độ khớp từ trình duyệt, tính góc gối, rồi gửi kết quả về.
 */
@Component
public class PoseWebSocketHandler extends TextWebSocketHandler {

    private static final Logger log = LoggerFactory.getLogger(PoseWebSocketHandler.class);

    private final JsonMapper jsonMapper;
    private long frameCount = 0;

    // Spring tự đưa JsonMapper (công cụ đọc/ghi JSON) vào đây khi tạo class này
    public PoseWebSocketHandler(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        log.info("Trình duyệt đã kết nối: {}", session.getId());
    }

    // Chạy mỗi khi trình duyệt gửi một tin nhắn (= một khung hình)
    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws IOException {
        // 1. Chuyển chuỗi JSON thành đối tượng Java
        PoseFrame frame = jsonMapper.readValue(message.getPayload(), PoseFrame.class);
        List<Landmark> p = frame.landmarks();

        // 2. Quay từ bên hông thì một chân bị che. Chọn bên chân AI nhìn thấy rõ hơn.
        boolean useLeft = p.get(PoseFrame.LEFT_KNEE).visibility() >= p.get(PoseFrame.RIGHT_KNEE).visibility();
        Landmark hip = p.get(useLeft ? PoseFrame.LEFT_HIP : PoseFrame.RIGHT_HIP);
        Landmark knee = p.get(useLeft ? PoseFrame.LEFT_KNEE : PoseFrame.RIGHT_KNEE);
        Landmark ankle = p.get(useLeft ? PoseFrame.LEFT_ANKLE : PoseFrame.RIGHT_ANKLE);

        // 3. Tính góc gối = góc hông - gối - cổ chân
        double kneeAngle = AngleCalculator.angleAt(hip, knee, ankle, frame.width(), frame.height());
        AngleResult result = new AngleResult(useLeft ? "LEFT" : "RIGHT", kneeAngle, knee.visibility());

        // 4. Gửi kết quả về trình duyệt dưới dạng JSON
        session.sendMessage(new TextMessage(jsonMapper.writeValueAsString(result)));

        // Khoảng 30 khung hình/giây, nên chỉ in 1 lần mỗi 30 khung cho đỡ rối log
        frameCount++;
        if (frameCount % 30 == 0) {
            log.info("Khung #{}: chân {}, góc gối = {}°, chắc chắn = {}",
                    frameCount, result.side(),
                    String.format("%.1f", kneeAngle),
                    String.format("%.2f", knee.visibility()));
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        log.info("Trình duyệt đã ngắt kết nối: {}", session.getId());
    }
}
