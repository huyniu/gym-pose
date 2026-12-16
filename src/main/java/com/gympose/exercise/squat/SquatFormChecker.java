package com.gympose.exercise.squat;

import com.gympose.rep.EmaFilter;

import java.util.EnumSet;
import java.util.Set;

/**
 * Kiểm tra lỗi kỹ thuật squat.
 *
 * Có 2 loại kết quả:
 *  - Lỗi của KHUNG HÌNH hiện tại: để tô đỏ khung xương ngay lập tức.
 *  - Lỗi của cả MỘT LẦN TẬP: tổng kết khi lần tập kết thúc, dùng để báo cáo và thống kê.
 *    Một lỗi chỉ được tính khi xuất hiện ở ít nhất minErrorFrames khung hình, để lọc nhiễu.
 */
public class SquatFormChecker {

    private static final double EMA_ALPHA = 0.3;

    private final SquatThresholds t;
    private final EmaFilter thighFilter = new EmaFilter(EMA_ALPHA);
    private final EmaFilter trunkFilter = new EmaFilter(EMA_ALPHA);
    private final EmaFilter heelFilter = new EmaFilter(EMA_ALPHA);

    // Số liệu gom trong lần tập đang diễn ra
    private double deepestThigh = Double.POSITIVE_INFINITY; // góc đùi thấp nhất (= sâu nhất)
    private int trunkErrorFrames = 0;
    private int heelErrorFrames = 0;

    public SquatFormChecker(SquatThresholds thresholds) {
        this.t = thresholds;
    }

    /**
     * Xử lý một khung hình.
     *
     * @param inRep true nếu người tập đang trong một lần squat (không phải đang đứng yên)
     * @return các lỗi đang mắc ở khung hình này
     */
    public Set<SquatError> onFrame(SquatMeasurements m, boolean inRep) {
        Set<SquatError> current = EnumSet.noneOf(SquatError.class);

        // S1 – độ sâu: chỉ ghi lại điểm sâu nhất, kết luận khi hết lần tập
        double thigh = thighFilter.update(m.thighAboveHorizontal());
        if (inRep) {
            deepestThigh = Math.min(deepestThigh, thigh);
        }

        // S3 – thân đổ về trước: chỉ xét khi đang squat (lúc đứng thẳng thân và cẳng chân đều gần 0°)
        if (m.trunkOverTibia() != null) {
            double trunk = trunkFilter.update(m.trunkOverTibia());
            if (inRep && trunk > t.maxTrunkOverTibia()) {
                current.add(SquatError.TRUNK_TOO_FORWARD);
                trunkErrorFrames++;
            }
        }

        // S4 – gót nhấc lên: xét cả lúc đứng
        if (m.heelRise() != null) {
            double heel = heelFilter.update(m.heelRise());
            if (heel > t.maxHeelRise()) {
                current.add(SquatError.HEEL_LIFT);
                if (inRep) heelErrorFrames++;
            }
        }
        return current;
    }

    /** Gọi khi một lần tập kết thúc. Trả về các lỗi của lần đó, rồi xóa số liệu để chuẩn bị lần sau. */
    public Set<SquatError> finishRep() {
        Set<SquatError> errors = EnumSet.noneOf(SquatError.class);
        if (deepestThigh > t.maxThighAboveHorizontal()) {
            errors.add(SquatError.NOT_DEEP_ENOUGH);
        }
        if (trunkErrorFrames >= t.minErrorFrames()) {
            errors.add(SquatError.TRUNK_TOO_FORWARD);
        }
        if (heelErrorFrames >= t.minErrorFrames()) {
            errors.add(SquatError.HEEL_LIFT);
        }
        clearRep();
        return errors;
    }

    /** Xóa hết, kể cả bộ lọc (khi mất dấu người tập). */
    public void reset() {
        clearRep();
        thighFilter.reset();
        trunkFilter.reset();
        heelFilter.reset();
    }

    private void clearRep() {
        deepestThigh = Double.POSITIVE_INFINITY;
        trunkErrorFrames = 0;
        heelErrorFrames = 0;
    }
}
