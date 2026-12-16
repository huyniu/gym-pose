package com.gympose.pose;

import com.gympose.rep.Phase;

/**
 * Kết quả Java gửi về trình duyệt sau mỗi khung hình.
 * side: bên chân được dùng để tính ("LEFT" hoặc "RIGHT").
 * kneeAngle: góc gối đã làm mượt (độ).
 * visibility: mức AI chắc chắn nhìn thấy đầu gối (0..1).
 * phase: đang ở giai đoạn nào của động tác.
 * reps: số lần đã tập.
 * readyPercent: tiến độ chờ bắt đầu (0..100). 100 = đang đếm.
 */
public record SquatFeedback(String side, double kneeAngle, double visibility, Phase phase, int reps,
                            int readyPercent) {
}
