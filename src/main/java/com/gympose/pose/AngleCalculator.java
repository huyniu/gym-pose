package com.gympose.pose;

/**
 * Tính góc tại một khớp từ 3 điểm, ví dụ góc gối = góc hông - GỐI - cổ chân.
 * Điểm ở giữa (b) là đỉnh của góc.
 */
public final class AngleCalculator {

    private AngleCalculator() {
        // Chỉ chứa hàm static, không cần tạo object
    }

    /**
     * @param width  chiều rộng khung hình (pixel)
     * @param height chiều cao khung hình (pixel)
     * @return góc tại b, đơn vị độ (0..180)
     */
    public static double angleAt(Landmark a, Landmark b, Landmark c, int width, int height) {
        // x, y của MediaPipe là tỉ lệ 0..1. Khung 640x480 không vuông, nên phải đổi ra pixel
        // trước, nếu không góc sẽ bị méo.
        double ax = a.x() * width, ay = a.y() * height;
        double bx = b.x() * width, by = b.y() * height;
        double cx = c.x() * width, cy = c.y() * height;

        // Vector từ đỉnh b đi tới a, và từ b đi tới c
        double bax = ax - bx, bay = ay - by;
        double bcx = cx - bx, bcy = cy - by;

        // Công thức: cos(góc) = (BA · BC) / (|BA| * |BC|)
        double dot = bax * bcx + bay * bcy;
        double lengths = Math.hypot(bax, bay) * Math.hypot(bcx, bcy);
        if (lengths == 0) {
            return 0; // 2 điểm trùng nhau, không tính được góc
        }

        // Giới hạn trong [-1, 1] vì sai số làm tròn có thể làm giá trị vượt ra ngoài một chút
        double cos = Math.max(-1, Math.min(1, dot / lengths));
        return Math.toDegrees(Math.acos(cos));
    }
}
