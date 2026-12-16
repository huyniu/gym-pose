package com.gympose.pose;

import com.gympose.rep.EmaFilter;
import com.gympose.rep.RepCounter;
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
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Nhận tọa độ khớp từ trình duyệt, tính góc gối, đếm số lần squat, rồi gửi kết quả về.
 */
@Component
public class PoseWebSocketHandler extends TextWebSocketHandler {

    private static final Logger log = LoggerFactory.getLogger(PoseWebSocketHandler.class);

    // TẠM THỜI: các ngưỡng này để làm thử. Sau sẽ lấy từ tài liệu khoa học và lưu trong DB.
    private static final double TOP_ANGLE = 160;      // đứng thẳng
    private static final double BOTTOM_ANGLE = 100;   // đã xuống đủ sâu để tính 1 lần
    private static final double MARGIN = 10;          // vùng đệm chống rung
    private static final double EMA_ALPHA = 0.3;      // độ mượt
    private static final double MIN_VISIBILITY = 0.5; // dưới mức này coi như không thấy chân

    /** Trạng thái riêng của mỗi người đang kết nối. */
    private static class ExerciseSession {
        final EmaFilter angleFilter = new EmaFilter(EMA_ALPHA);
        final RepCounter counter = new RepCounter(TOP_ANGLE, BOTTOM_ANGLE, MARGIN);
        long frameCount = 0;
    }

    private final JsonMapper jsonMapper;

    // Mỗi kết nối (session) có một bộ đếm riêng, tìm theo id của session.
    // ConcurrentHashMap: an toàn khi nhiều người kết nối cùng lúc.
    private final Map<String, ExerciseSession> sessions = new ConcurrentHashMap<>();

    public PoseWebSocketHandler(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        sessions.put(session.getId(), new ExerciseSession());
        log.info("Trình duyệt đã kết nối: {}", session.getId());
    }

    // Chạy mỗi khi trình duyệt gửi một tin nhắn (= một khung hình)
    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws IOException {
        ExerciseSession state = sessions.get(session.getId());
        PoseFrame frame = jsonMapper.readValue(message.getPayload(), PoseFrame.class);
        List<Landmark> p = frame.landmarks();

        // 1. Chọn bên chân AI nhìn thấy rõ hơn
        boolean useLeft = p.get(PoseFrame.LEFT_KNEE).visibility() >= p.get(PoseFrame.RIGHT_KNEE).visibility();
        Landmark hip = p.get(useLeft ? PoseFrame.LEFT_HIP : PoseFrame.RIGHT_HIP);
        Landmark knee = p.get(useLeft ? PoseFrame.LEFT_KNEE : PoseFrame.RIGHT_KNEE);
        Landmark ankle = p.get(useLeft ? PoseFrame.LEFT_ANKLE : PoseFrame.RIGHT_ANKLE);

        // 2. Tính góc gối, rồi làm mượt
        double rawAngle = AngleCalculator.angleAt(hip, knee, ankle, frame.width(), frame.height());
        double angle = state.angleFilter.update(rawAngle);

        // 3. Chỉ cho bộ đếm dùng khung hình mà AI thấy rõ chân, tránh đếm theo số liệu đoán mò
        if (knee.visibility() >= MIN_VISIBILITY) {
            state.counter.update(angle);
        }

        // 4. Gửi kết quả về trình duyệt
        SquatFeedback feedback = new SquatFeedback(useLeft ? "LEFT" : "RIGHT", angle,
                knee.visibility(), state.counter.phase(), state.counter.reps());
        session.sendMessage(new TextMessage(jsonMapper.writeValueAsString(feedback)));

        state.frameCount++;
        if (state.frameCount % 30 == 0) {
            log.info("Khung #{}: góc gối = {}°, trạng thái = {}, số lần = {}",
                    state.frameCount, String.format("%.1f", angle), feedback.phase(), feedback.reps());
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        ExerciseSession state = sessions.remove(session.getId());
        log.info("Trình duyệt đã ngắt kết nối: {}. Tổng số lần: {}",
                session.getId(), state == null ? 0 : state.counter.reps());
    }
}
