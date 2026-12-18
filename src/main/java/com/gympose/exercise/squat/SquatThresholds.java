package com.gympose.exercise.squat;

/**
 * Tất cả ngưỡng dùng cho bài squat, gom một chỗ.
 * Sau này các giá trị sẽ được đọc từ database để admin chỉnh được mà không sửa code.
 * Nguồn và mức xác minh của từng ngưỡng: xem docs/nguong-ky-thuat.md.
 *
 * @param countTopAngle           góc gối từ mức này trở lên = đứng thẳng (dùng để đếm)
 * @param countBottomAngle        góc gối từ mức này trở xuống = tính 1 lần (dùng để đếm)
 * @param countMargin             vùng đệm chống rung của bộ đếm
 * @param maxThighAboveHorizontal S1 – ở điểm thấp nhất, đùi được phép cao hơn phương ngang tối đa bao nhiêu độ.
 *                                Myer 2014: đùi ít nhất song song (= 0°). Phần cộng thêm là sai số đo, cần hiệu chỉnh.
 * @param maxTrunkOverTibia       S3 – thân được phép nghiêng hơn cẳng chân tối đa bao nhiêu độ.
 *                                Myer 2014: thân song song cẳng chân (= 0°). Phần cộng thêm cần hiệu chỉnh.
 * @param maxHeelRise             S4 – gót được nhấc lên tối đa bao nhiêu, tính theo tỉ lệ chiều dài cẳng chân.
 *                                Myer 2014: cả bàn chân chạm đất. Con số cần hiệu chỉnh.
 * @param minErrorFrames          số khung hình sai tối thiểu trong một lần tập mới tính là lỗi (lọc nhiễu)
 */
public record SquatThresholds(
        double countTopAngle,
        double countBottomAngle,
        double countMargin,
        double maxThighAboveHorizontal,
        double maxTrunkOverTibia,
        double maxHeelRise,
        int minErrorFrames
) {

    /** Giá trị mặc định. Các số có đánh dấu "hiệu chỉnh" sẽ được chỉnh lại trên bộ video thực nghiệm. */
    public static SquatThresholds defaults() {
        return new SquatThresholds(
                160,   // đứng thẳng
                100,   // tính 1 lần
                10,    // vùng đệm
                10,    // S1: 0° theo Myer + 10° sai số (hiệu chỉnh)
                20,    // S3: 0° theo Myer + 20° sai số (hiệu chỉnh)
                0.25,  // S4: 25% chiều dài cẳng chân. Hiệu chỉnh 18/12/2026: gót giữ chạm đất mà số đo vẫn rung tới 0,21
                5      // ~0,17 giây ở 30 khung hình/giây
        );
    }
}
