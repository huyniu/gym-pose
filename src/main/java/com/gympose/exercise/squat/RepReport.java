package com.gympose.exercise.squat;

import java.util.Set;

/**
 * Tổng kết một lần squat: các lỗi, kèm số đo "tệ nhất" trong lần đó.
 * Số đo dùng để hiệu chỉnh ngưỡng khi làm thực nghiệm.
 *
 * @param errors             các lỗi của lần này
 * @param deepestThigh       đùi xuống thấp nhất: cao hơn phương ngang bao nhiêu độ (âm = sâu hơn song song)
 * @param maxTrunkOverTibia  thân nghiêng hơn cẳng chân nhiều nhất bao nhiêu độ; null nếu không đo được
 * @param maxHeelRise        gót nhấc cao nhất (tỉ lệ chiều dài cẳng chân); null nếu không đo được
 */
public record RepReport(Set<SquatError> errors, double deepestThigh, Double maxTrunkOverTibia, Double maxHeelRise) {

    /** Một dòng dễ đọc để in ra log. */
    public String describe() {
        return String.format("đùi sâu nhất = %.1f° | thân hơn cẳng chân tối đa = %s | gót nhấc tối đa = %s | lỗi = %s",
                deepestThigh,
                maxTrunkOverTibia == null ? "không đo được" : String.format("%.1f°", maxTrunkOverTibia),
                maxHeelRise == null ? "không đo được" : String.format("%.3f", maxHeelRise),
                errors.isEmpty() ? "không" : errors.stream().map(SquatError::code).toList());
    }
}
