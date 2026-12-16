package com.gympose.exercise;

import com.gympose.pose.AngleCalculator;
import com.gympose.pose.Landmark;
import com.gympose.pose.PoseFrame;
import com.gympose.pose.SquatFeedback;
import com.gympose.rep.EmaFilter;
import com.gympose.rep.Phase;
import com.gympose.rep.ReadyDetector;
import com.gympose.rep.RepCounter;

import java.util.List;

/**
 * Phân tích squat cho MỘT người tập. Mỗi kết nối tạo một object riêng.
 *
 * Quy trình mỗi khung hình:
 *  1. Chọn chân để tính (khóa lại sau khi đã sẵn sàng)
 *  2. Kiểm tra chân có nằm trong khung hình và thấy rõ không
 *  3. Tính góc gối, làm mượt
 *  4. Chưa sẵn sàng: chờ người tập đứng yên, thấy toàn thân trong 1 giây
 *     Đã sẵn sàng: đưa góc vào bộ đếm
 *  5. Mất dấu người tập quá lâu: quay về chờ
 */
public class SquatAnalyzer {

    // TẠM THỜI: các ngưỡng này để làm thử. Sau sẽ lấy từ tài liệu khoa học và lưu trong DB.
    static final double TOP_ANGLE = 160;      // đứng thẳng
    static final double BOTTOM_ANGLE = 100;   // đã xuống đủ sâu để tính 1 lần
    static final double MARGIN = 10;          // vùng đệm chống rung
    static final double EMA_ALPHA = 0.3;      // độ mượt
    static final double MIN_VISIBILITY = 0.5; // dưới mức này coi như không thấy
    static final int FRAMES_TO_START = 30;    // ~1 giây đứng yên mới bắt đầu đếm
    static final double MAX_MOVE = 0.05;      // đứng yên = hông lệch không quá 5% khung hình
    static final int FRAMES_TO_LOSE = 30;     // mất dấu ~1 giây thì quay về chờ

    private enum Side { LEFT, RIGHT }

    private record Leg(Landmark hip, Landmark knee, Landmark ankle) { }

    private final EmaFilter angleFilter = new EmaFilter(EMA_ALPHA);
    private final RepCounter counter = new RepCounter(TOP_ANGLE, BOTTOM_ANGLE, MARGIN);
    private final ReadyDetector readyDetector = new ReadyDetector(TOP_ANGLE, FRAMES_TO_START, MAX_MOVE);

    private boolean ready = false;
    private Side lockedSide = null; // null = chưa khóa, mỗi khung tự chọn chân rõ hơn
    private int lostFrames = 0;
    private double angle = 0;       // góc gối đã làm mượt gần nhất

    public SquatFeedback analyze(PoseFrame frame) {
        List<Landmark> p = frame.landmarks();

        // 1. Chọn chân
        Side side = lockedSide != null ? lockedSide : clearerSide(p);
        Leg leg = leg(p, side);

        // 2. Khung hình có dùng được không
        boolean valid = isUsable(leg.hip()) && isUsable(leg.knee()) && isUsable(leg.ankle());

        // 3. Tính góc. Khung hình không dùng được thì giữ góc cũ, không đưa vào bộ lọc.
        if (valid) {
            double raw = AngleCalculator.angleAt(leg.hip(), leg.knee(), leg.ankle(), frame.width(), frame.height());
            angle = angleFilter.update(raw);
        }

        if (!ready) {
            // 4a. Chờ người tập vào vị trí
            if (readyDetector.update(valid, angle, leg.hip().x())) {
                ready = true;
                lockedSide = side; // quay từ bên hông: từ giờ chỉ dùng chân này
                lostFrames = 0;
                counter.reset();
                counter.update(angle); // góc đang >= TOP_ANGLE nên chuyển sang TOP
            }
        } else if (valid) {
            // 4b. Đang tập: đếm
            lostFrames = 0;
            counter.update(angle);
        } else if (++lostFrames > FRAMES_TO_LOSE) {
            // 5. Mất dấu quá lâu (đi ra khỏi khung hình): quay về chờ, giữ số lần đã đếm
            ready = false;
            lockedSide = null;
            readyDetector.reset();
            counter.reset();
            angleFilter.reset();
        }

        return new SquatFeedback(side.name(), angle, leg.knee().visibility(),
                counter.phase(), counter.reps(), ready ? 100 : readyDetector.progressPercent());
    }

    private static Side clearerSide(List<Landmark> p) {
        double left = p.get(PoseFrame.LEFT_HIP).visibility() + p.get(PoseFrame.LEFT_KNEE).visibility()
                + p.get(PoseFrame.LEFT_ANKLE).visibility();
        double right = p.get(PoseFrame.RIGHT_HIP).visibility() + p.get(PoseFrame.RIGHT_KNEE).visibility()
                + p.get(PoseFrame.RIGHT_ANKLE).visibility();
        return left >= right ? Side.LEFT : Side.RIGHT;
    }

    private static Leg leg(List<Landmark> p, Side side) {
        return side == Side.LEFT
                ? new Leg(p.get(PoseFrame.LEFT_HIP), p.get(PoseFrame.LEFT_KNEE), p.get(PoseFrame.LEFT_ANKLE))
                : new Leg(p.get(PoseFrame.RIGHT_HIP), p.get(PoseFrame.RIGHT_KNEE), p.get(PoseFrame.RIGHT_ANKLE));
    }

    /** Điểm dùng được: AI thấy rõ VÀ nằm trong khung hình (x, y trong khoảng 0..1). */
    private static boolean isUsable(Landmark l) {
        return l.visibility() >= MIN_VISIBILITY
                && l.x() >= 0 && l.x() <= 1
                && l.y() >= 0 && l.y() <= 1;
    }

    public Phase phase() {
        return counter.phase();
    }

    public int reps() {
        return counter.reps();
    }
}
