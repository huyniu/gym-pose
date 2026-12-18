package com.gympose.exercise.squat;

import com.gympose.rep.Phase;

import java.util.List;

/**
 * Kết quả Java gửi về trình duyệt sau mỗi khung hình.
 *
 * @param side           bên chân được dùng để tính ("LEFT" hoặc "RIGHT")
 * @param kneeAngle      góc gối đã làm mượt (độ)
 * @param visibility     mức AI chắc chắn nhìn thấy đầu gối (0..1)
 * @param phase          đang ở giai đoạn nào của động tác
 * @param reps           tổng số lần đã tập
 * @param correctReps    số lần tập đúng kỹ thuật
 * @param readyPercent   tiến độ chờ bắt đầu (0..100); 100 = đang đếm
 * @param frameErrors    lời nhắc lỗi đang mắc ở khung hình này (rỗng = đang đúng)
 * @param lastRepErrors  lời nhắc lỗi của lần tập vừa xong (rỗng = lần đó đúng)
 * @param lastRepCounted lần vừa xong có được đếm không (false = xuống chưa đủ để tính)
 */
public record SquatFeedback(
        String side,
        double kneeAngle,
        double visibility,
        Phase phase,
        int reps,
        int correctReps,
        int readyPercent,
        List<String> frameErrors,
        List<String> lastRepErrors,
        boolean lastRepCounted,
        boolean facingCamera   // true = đang quay mặt về camera, không chấm điểm được
) {
}
