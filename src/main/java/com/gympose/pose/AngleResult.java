package com.gympose.pose;

/**
 * Kết quả Java gửi về trình duyệt sau mỗi khung hình.
 * side: bên chân được dùng để tính ("LEFT" hoặc "RIGHT").
 * kneeAngle: góc gối (độ).
 * visibility: mức AI chắc chắn nhìn thấy đầu gối (0..1).
 */
public record AngleResult(String side, double kneeAngle, double visibility) {
}
