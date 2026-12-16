package com.gympose.exercise.squat;

/**
 * Các số đo của một khung hình, dùng để kiểm tra lỗi.
 *
 * @param thighAboveHorizontal đùi cao hơn phương ngang bao nhiêu độ (0 = song song)
 * @param trunkOverTibia       thân nghiêng hơn cẳng chân bao nhiêu độ; null nếu không thấy rõ vai
 * @param heelRise             gót nhấc lên bao nhiêu, theo tỉ lệ chiều dài cẳng chân; null nếu không đo được
 */
public record SquatMeasurements(double thighAboveHorizontal, Double trunkOverTibia, Double heelRise) {
}
