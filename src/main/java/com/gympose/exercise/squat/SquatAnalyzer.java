package com.gympose.exercise.squat;

import com.gympose.pose.AngleCalculator;
import com.gympose.pose.BodyGeometry;
import com.gympose.pose.Landmark;
import com.gympose.pose.PoseFrame;
import com.gympose.rep.EmaFilter;
import com.gympose.rep.Phase;
import com.gympose.rep.ReadyDetector;
import com.gympose.rep.RepCounter;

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

    static final double EMA_ALPHA = 0.3;      // độ mượt góc gối
    static final double MIN_VISIBILITY = 0.5; // dưới mức này coi như không thấy
    static final int FRAMES_TO_START = 30;    // ~1 giây đứng yên mới bắt đầu đếm
    static final double MAX_MOVE = 0.05;      // đứng yên = hông lệch không quá 5% khung hình
    static final int FRAMES_TO_LOSE = 30;     // mất dấu ~1 giây thì quay về chờ

    private enum Side { LEFT, RIGHT }

    /** Các điểm khớp của một bên cơ thể. */
    private record Body(Landmark shoulder, Landmark hip, Landmark knee, Landmark ankle, Landmark heel) { }

    private final EmaFilter angleFilter = new EmaFilter(EMA_ALPHA);
    private final RepCounter counter;
    private final ReadyDetector readyDetector;
    private final SquatFormChecker formChecker;

    private boolean ready = false;
    private Side lockedSide = null; // null = chưa khóa, mỗi khung tự chọn bên rõ hơn
    private int lostFrames = 0;
    private double angle = 0;       // góc gối đã làm mượt gần nhất

    // Mốc để đo gót nhấc lên: vị trí gót lúc đứng yên ban đầu
    private Double baselineHeelY = null; // pixel
    private double tibiaLength = 0;      // pixel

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

        // 1. Chọn bên
        Side side = lockedSide != null ? lockedSide : clearerSide(p);
        Body b = body(p, side);

        // 2. Khung hình có dùng được không (cần thấy rõ hông, gối, cổ chân)
        boolean valid = isUsable(b.hip()) && isUsable(b.knee()) && isUsable(b.ankle());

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
                setHeelBaseline(b, w, h);
            }
        } else if (valid) {
            // 4b. Đang tập
            lostFrames = 0;
            if (baselineHeelY == null && counter.phase() == Phase.TOP) {
                setHeelBaseline(b, w, h); // lúc bắt đầu chưa thấy rõ gót thì lấy mốc sau
            }

            Phase before = counter.phase();
            int repsBefore = counter.reps();
            Phase after = counter.update(angle);

            boolean inRep = isInRep(before) || isInRep(after);
            frameErrors = formChecker.onFrame(measure(b, w, h), inRep);

            if (counter.reps() > repsBefore) {
                // Vừa xong một lần được đếm
                Set<SquatError> repErrors = formChecker.finishRep();
                if (repErrors.isEmpty()) correctReps++;
                lastRepErrors = messages(repErrors);
                lastRepCounted = true;
            } else if (isInRep(before) && after == Phase.TOP) {
                // Xuống chưa tới ngưỡng đếm rồi đứng lên lại: không đếm, nhưng báo lỗi chưa đủ sâu
                Set<SquatError> repErrors = formChecker.finishRep();
                repErrors.add(SquatError.NOT_DEEP_ENOUGH);
                lastRepErrors = messages(repErrors);
                lastRepCounted = false;
            }
        } else if (++lostFrames > FRAMES_TO_LOSE) {
            // 5. Mất dấu quá lâu (đi ra khỏi khung hình): quay về chờ, giữ số lần đã đếm
            ready = false;
            lockedSide = null;
            readyDetector.reset();
            counter.reset();
            formChecker.reset();
            angleFilter.reset();
            baselineHeelY = null;
        }

        return new SquatFeedback(side.name(), angle, b.knee().visibility(),
                counter.phase(), counter.reps(), correctReps,
                ready ? 100 : readyDetector.progressPercent(),
                messages(frameErrors), lastRepErrors, lastRepCounted);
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

        Double heelRise = null;
        if (baselineHeelY != null && tibiaLength > 0 && isUsable(b.heel())) {
            heelRise = (baselineHeelY - b.heel().y() * h) / tibiaLength; // dương = gót cao hơn lúc đầu
        }
        return new SquatMeasurements(thigh, trunkOverTibia, heelRise);
    }

    private void setHeelBaseline(Body b, int w, int h) {
        if (isUsable(b.heel())) {
            baselineHeelY = b.heel().y() * h;
            tibiaLength = BodyGeometry.distance(b.knee(), b.ankle(), w, h);
        }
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
                        p.get(PoseFrame.LEFT_ANKLE), p.get(PoseFrame.LEFT_HEEL))
                : new Body(p.get(PoseFrame.RIGHT_SHOULDER), p.get(PoseFrame.RIGHT_HIP), p.get(PoseFrame.RIGHT_KNEE),
                        p.get(PoseFrame.RIGHT_ANKLE), p.get(PoseFrame.RIGHT_HEEL));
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
