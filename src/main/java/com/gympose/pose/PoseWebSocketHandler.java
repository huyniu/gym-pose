package com.gympose.pose;

import com.gympose.exercise.squat.SquatAnalyzer;
import com.gympose.exercise.squat.SquatFeedback;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Nhận tọa độ khớp từ trình duyệt, chuyển cho SquatAnalyzer phân tích, rồi gửi kết quả về.
 * Class này chỉ lo nhận/gửi dữ liệu. Logic squat nằm trong SquatAnalyzer.
 */
@Component
public class PoseWebSocketHandler extends TextWebSocketHandler {

    private static final Logger log = LoggerFactory.getLogger(PoseWebSocketHandler.class);

    private final JsonMapper jsonMapper;

    // Mỗi kết nối (session) có một bộ phân tích riêng, tìm theo id của session.
    // ConcurrentHashMap: an toàn khi nhiều người kết nối cùng lúc.
    private final Map<String, SquatAnalyzer> analyzers = new ConcurrentHashMap<>();
    private final Map<String, Long> frameCounts = new ConcurrentHashMap<>();

    public PoseWebSocketHandler(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        analyzers.put(session.getId(), new SquatAnalyzer());
        frameCounts.put(session.getId(), 0L);
        log.info("Trình duyệt đã kết nối: {}", session.getId());
    }

    // Chạy mỗi khi trình duyệt gửi một tin nhắn (= một khung hình)
    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws IOException {
        PoseFrame frame = jsonMapper.readValue(message.getPayload(), PoseFrame.class);
        SquatFeedback feedback = analyzers.get(session.getId()).analyze(frame);
        session.sendMessage(new TextMessage(jsonMapper.writeValueAsString(feedback)));

        long n = frameCounts.merge(session.getId(), 1L, Long::sum);
        if (n % 30 == 0) {
            log.info("Khung #{}: góc gối = {}°, trạng thái = {}, số lần = {} (đúng {}), lỗi = {}",
                    n, String.format("%.1f", feedback.kneeAngle()), feedback.phase(), feedback.reps(),
                    feedback.correctReps(), feedback.frameErrors());
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        SquatAnalyzer analyzer = analyzers.remove(session.getId());
        frameCounts.remove(session.getId());
        log.info("Trình duyệt đã ngắt kết nối: {}. Tổng số lần: {}, đúng kỹ thuật: {}",
                session.getId(), analyzer == null ? 0 : analyzer.reps(),
                analyzer == null ? 0 : analyzer.correctReps());
    }
}
