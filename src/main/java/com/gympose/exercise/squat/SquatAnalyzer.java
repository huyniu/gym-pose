package com.gympose.exercise.squat;

import com.gympose.pose.AngleCalculator;
import com.gympose.pose.BodyGeometry;
import com.gympose.pose.Landmark;
import com.gympose.pose.PoseFrame;
import com.gympose.rep.EmaFilter;
import com.gympose.rep.Phase;
import com.gympose.rep.ReadyDetector;
import com.gympose.rep.RepCounter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Phân tích squat cho MỘT người tập. Mỗi kết nối tạo một object riêng.
 *
 * Quy trình mỗi khung hình:
 *  1. Chọn chân để tính (khóa lại sau khi đã sẵn sàng)
 *  2. Kiểm tra chân có nằm trong khung hình và thấy rõ không
 *  3. Tính góc gối, làm mượt
 *  4. Chưa sẵn sàng: chờ người tập đứng yên, thấy toàn thân trong 1 giây
 *     Đã sẵn sàng: đếm số lần + kiểm tra lỗi kỹ thuật
 *  5. Mất dấu người tập quá lâu: quay về chờ
 */
public class SquatAnalyzer {

    private static final Logger log = LoggerFactory.getLogger(SquatAnalyzer.class);

    static final double EMA_ALPHA = 0.3;      // độ mượt góc gối
    static final double MIN_VISIBILITY = 0.5; // dưới mức này coi như không thấy
    static final int FRAMES_TO_START = 30;    // ~1 giây đứng yên mới bắt đầu đếm
    static final double MAX_MOVE = 0.05;      // đứng yên = hông lệch không quá 5% khung hình
    static final int FRAMES_TO_LOSE = 30;     // mất dấu ~1 giây thì quay về chờ

    private enum Side { LEFT, RIGHT }

    /** Các điểm khớp của một bên cơ thể. */
    private record Body(Landmark shoulder, Landmark hip, Landmark knee, Landmark ankle,
                        Landmark heel, Landmark toe) { }

    // Đứng nghiêng: hai vai (và hai hông) gần như chồng lên nhau trên ảnh.
    // Đứng chính diện: hai vai cách nhau gần bằng chiều dài thân. Trên mức này coi như KHÔNG đứng nghiêng.
    // [Ước đoán] 0.5 ứng với xoay khoảng 30–40° khỏi tư thế nghiêng; cần hiệu chỉnh bằng video thật.
    static final double MAX_SIDE_RATIO = 0.5;

    static final double MIN_DEPTH_GAP = 0.02; // chênh lệch độ sâu z tối thiểu để biết chân nào gần camera hơn

    private final EmaFilter angleFilter = new EmaFilter(EMA_ALPHA);
    private final EmaFilter sideRatioFilter = new EmaFilter(0.2);
    // Chênh lệch độ sâu (z) giữa chân trái và chân phải, làm mượt qua nhiều khung hình (alpha nhỏ = rất mượt)
    private final EmaFilter depthGapFilter = new EmaFilter(0.1);
    // Mốc chênh lệch độ cao giữa mũi bàn chân và gót lúc đứng thẳng
    private final EmaFilter footBaselineFilter = new EmaFilter(0.1);
    private final RepCounter counter;
    private final ReadyDetector readyDetector;
    private final SquatFormChecker formChecker;

    private boolean ready = false;
    private Side lockedSide = null; // null = chưa khóa, mỗi khung tự chọn bên rõ hơn
    private int lostFrames = 0;
    private double angle = 0;       // góc gối đã làm mượt gần nhất

    private Double footBaseline = null;  // pixel; null = chưa có mốc

    private int correctReps = 0;
    private List<String> lastRepErrors = List.of();
    private boolean lastRepCounted = false;

    public SquatAnalyzer() {
        this(SquatThresholds.defaults());
    }

    public SquatAnalyzer(SquatThresholds t) {
        this.counter = new RepCounter(t.countTopAngle(), t.countBottomAngle(), t.countMargin());
        this.readyDetector = new ReadyDetector(t.countTopAngle(), FRAMES_TO_START, MAX_MOVE);
        this.formChecker = new SquatFormChecker(t);
    }

    public SquatFeedback analyze(PoseFrame frame) {
        int w = frame.width(), h = frame.height();
        List<Landmark> p = frame.landmarks();

        // 1. Chọn bên: chân GẦN camera hơn (chân phía sau bị che, AI chỉ đoán nên vị trí nhảy lung tung)
        Side side = lockedSide != null ? lockedSide : nearerSide(p);
        Body b = body(p, side);

        // 2. Khung hình có dùng được không: cần thấy rõ hông, gối, cổ chân VÀ phải đứng nghiêng.
        //    Đứng chính diện thì đùi chĩa về camera, số đo 2D sai hết nên không chấm điểm.
        double sideRatio = sideRatioFilter.update(sideRatio(p, w, h));
        boolean facingCamera = sideRatio > MAX_SIDE_RATIO;
        boolean valid = isUsable(b.hip()) && isUsable(b.knee()) && isUsable(b.ankle()) && !facingCamera;

        // 3. Tính góc gối. Khung hình không dùng được thì giữ góc cũ.
        if (valid) {
            angle = angleFilter.update(AngleCalculator.angleAt(b.hip(), b.knee(), b.ankle(), w, h));
        }

        Set<SquatError> frameErrors = EnumSet.noneOf(SquatError.class);

        if (!ready) {
            // 4a. Chờ người tập vào vị trí
            if (readyDetector.update(valid, angle, b.hip().x())) {
                ready = true;
                lockedSide = side; // quay từ bên hông: từ giờ chỉ dùng bên này
                lostFrames = 0;
                counter.reset();
                counter.update(angle); // góc đang >= ngưỡng đứng nên chuyển sang TOP
                formChecker.reset();
                footBaselineFilter.reset();
                footBaseline = null;
            }
        } else if (valid) {
            // 4b. Đang tập
            lostFrames = 0;
            if (counter.phase() == Phase.TOP) {
                updateFootBaseline(b, h); // lúc đứng thẳng: cập nhật mốc bàn chân
            }

            Phase before = counter.phase();
            int repsBefore = counter.reps();
            Phase after = counter.update(angle);

            boolean inRep = isInRep(before) || isInRep(after);
            frameErrors = formChecker.onFrame(measure(b, w, h), inRep);

            if (counter.reps() > repsBefore) {
                // Vừa xong một lần được đếm
                RepReport report = formChecker.finishRep();
                if (report.errors().isEmpty()) correctReps++;
                lastRepErrors = messages(report.errors());
                lastRepCounted = true;
                log.info("Lần #{} (chân {}, độ xoay {}): {}", counter.reps(), side, String.format("%.2f", sideRatio), report.describe());
            } else if (isInRep(before) && after == Phase.TOP) {
                // Xuống chưa tới ngưỡng đếm rồi đứng lên lại: không đếm, nhưng báo lỗi chưa đủ sâu
                RepReport report = formChecker.finishRep();
                report.errors().add(SquatError.NOT_DEEP_ENOUGH);
                lastRepErrors = messages(report.errors());
                lastRepCounted = false;
                log.info("Lần KHÔNG ĐẾM (chân {}, độ xoay {}): {}", side, String.format("%.2f", sideRatio), report.describe());
            }
        } else if (++lostFrames > FRAMES_TO_LOSE) {
            // 5. Mất dấu quá lâu (đi ra khỏi khung hình): quay về chờ, giữ số lần đã đếm
            ready = false;
            lockedSide = null;
            readyDetector.reset();
            counter.reset();
            formChecker.reset();
            angleFilter.reset();
            sideRatioFilter.reset();
            depthGapFilter.reset();
            footBaselineFilter.reset();
            footBaseline = null;
        }

        return new SquatFeedback(side.name(), angle, b.knee().visibility(),
                counter.phase(), counter.reps(), correctReps,
                ready ? 100 : readyDetector.progressPercent(),
                messages(frameErrors), lastRepErrors, lastRepCounted, facingCamera);
    }

    /**
     * Người tập xoay về phía camera bao nhiêu: khoảng cách NGANG giữa hai vai (và hai hông)
     * chia cho chiều dài thân. Khoảng 0 = đứng nghiêng hẳn, khoảng 0.8–1 = đứng chính diện.
     */
    private static double sideRatio(List<Landmark> p, int w, int h) {
        Landmark ls = p.get(PoseFrame.LEFT_SHOULDER), rs = p.get(PoseFrame.RIGHT_SHOULDER);
        Landmark lh = p.get(PoseFrame.LEFT_HIP), rh = p.get(PoseFrame.RIGHT_HIP);
        double shoulderGap = Math.abs(ls.x() - rs.x()) * w;
        double hipGap = Math.abs(lh.x() - rh.x()) * w;
        double dx = ((ls.x() + rs.x()) - (lh.x() + rh.x())) / 2 * w; // từ giữa hai hông lên giữa hai vai
        double dy = ((ls.y() + rs.y()) - (lh.y() + rh.y())) / 2 * h;
        double torso = Math.hypot(dx, dy);
        if (torso == 0) return 0;
        return (shoulderGap + hipGap) / 2 / torso;
    }

    /** Tính các số đo cần cho bộ kiểm tra lỗi. Phần nào không thấy rõ thì để null (bỏ qua luật đó). */
    private SquatMeasurements measure(Body b, int w, int h) {
        double thigh = BodyGeometry.thighAboveHorizontal(b.hip(), b.knee(), w, h);

        Double trunkOverTibia = null;
        if (isUsable(b.shoulder())) {
            double trunk = BodyGeometry.leanFromVertical(b.shoulder(), b.hip(), w, h);
            double tibia = BodyGeometry.leanFromVertical(b.knee(), b.ankle(), w, h);
            trunkOverTibia = trunk - tibia;
        }

        // Gót nhấc lên = gót đi lên so với MŨI BÀN CHÂN (không so với vị trí cố định trên ảnh).
        // Khi cả bàn chân rung theo khung hình, gót và mũi chân rung cùng nhau nên chênh lệch không đổi.
        Double heelRise = null;
        double tibiaLength = BodyGeometry.distance(b.knee(), b.ankle(), w, h);
        if (footBaseline != null && tibiaLength > 0 && isUsable(b.heel()) && isUsable(b.toe())) {
            heelRise = (footGap(b, h) - footBaseline) / tibiaLength; // dương = gót cao hơn lúc đứng
        }
        return new SquatMeasurements(thigh, trunkOverTibia, heelRise);
    }

    /** Mũi chân thấp hơn gót bao nhiêu pixel (trục y hướng xuống). Gót nhấc lên thì số này tăng. */
    private static double footGap(Body b, int h) {
        return (b.toe().y() - b.heel().y()) * h;
    }

    /** Lúc đứng thẳng: lấy trung bình chênh lệch gót – mũi chân làm mốc. */
    private void updateFootBaseline(Body b, int h) {
        if (isUsable(b.heel()) && isUsable(b.toe())) {
            footBaseline = footBaselineFilter.update(footGap(b, h));
        }
    }

    /**
     * Chân nào gần camera hơn. MediaPipe trả về z = độ sâu: z càng nhỏ thì điểm càng gần camera.
     * Lấy trung bình qua nhiều khung hình; nếu chưa phân biệt rõ thì dựa vào mức "thấy rõ" (visibility).
     */
    private Side nearerSide(List<Landmark> p) {
        double leftZ = p.get(PoseFrame.LEFT_HIP).z() + p.get(PoseFrame.LEFT_KNEE).z() + p.get(PoseFrame.LEFT_ANKLE).z();
        double rightZ = p.get(PoseFrame.RIGHT_HIP).z() + p.get(PoseFrame.RIGHT_KNEE).z() + p.get(PoseFrame.RIGHT_ANKLE).z();
        double gap = depthGapFilter.update((leftZ - rightZ) / 3);
        if (Math.abs(gap) >= MIN_DEPTH_GAP) {
            return gap < 0 ? Side.LEFT : Side.RIGHT;
        }
        return clearerSide(p);
    }

    private static boolean isInRep(Phase phase) {
        return phase == Phase.GOING_DOWN || phase == Phase.BOTTOM || phase == Phase.GOING_UP;
    }

    private static List<String> messages(Set<SquatError> errors) {
        return errors.stream().map(SquatError::message).toList();
    }

    private static Side clearerSide(List<Landmark> p) {
        double left = p.get(PoseFrame.LEFT_HIP).visibility() + p.get(PoseFrame.LEFT_KNEE).visibility()
                + p.get(PoseFrame.LEFT_ANKLE).visibility();
        double right = p.get(PoseFrame.RIGHT_HIP).visibility() + p.get(PoseFrame.RIGHT_KNEE).visibility()
                + p.get(PoseFrame.RIGHT_ANKLE).visibility();
        return left >= right ? Side.LEFT : Side.RIGHT;
    }

    private static Body body(List<Landmark> p, Side side) {
        return side == Side.LEFT
                ? new Body(p.get(PoseFrame.LEFT_SHOULDER), p.get(PoseFrame.LEFT_HIP), p.get(PoseFrame.LEFT_KNEE),
                        p.get(PoseFrame.LEFT_ANKLE), p.get(PoseFrame.LEFT_HEEL), p.get(PoseFrame.LEFT_FOOT_INDEX))
                : new Body(p.get(PoseFrame.RIGHT_SHOULDER), p.get(PoseFrame.RIGHT_HIP), p.get(PoseFrame.RIGHT_KNEE),
                        p.get(PoseFrame.RIGHT_ANKLE), p.get(PoseFrame.RIGHT_HEEL), p.get(PoseFrame.RIGHT_FOOT_INDEX));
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

    public int correctReps() {
        return correctReps;
    }
}
