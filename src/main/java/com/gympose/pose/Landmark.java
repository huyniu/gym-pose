package com.gympose.pose;

/**
 * Một điểm khớp do MediaPipe trả về.
 * x, y: vị trí theo tỉ lệ khung hình (0..1). z: độ sâu.
 * visibility: AI chắc chắn bao nhiêu là điểm này đang hiện trong hình (0..1).
 */
public record Landmark(double x, double y, double z, double visibility) {
}
