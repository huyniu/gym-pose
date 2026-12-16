package com.gympose.pose;

/**
 * Các phép đo hình học trên ảnh quay từ bên hông.
 * Mọi phép tính đều đổi tọa độ (0..1) ra pixel trước, để khung hình không vuông không làm méo góc.
 * Trục y của ảnh hướng XUỐNG: điểm càng thấp thì y càng lớn.
 */
public final class BodyGeometry {

    private BodyGeometry() {
    }

    /**
     * Đùi cao hơn phương ngang bao nhiêu độ (đường nối hông -> gối).
     * 90° = đứng thẳng (hông ngay trên gối), 0° = đùi song song mặt đất,
     * số âm = hông thấp hơn gối (xuống sâu hơn song song).
     */
    public static double thighAboveHorizontal(Landmark hip, Landmark knee, int width, int height) {
        double dx = Math.abs(hip.x() - knee.x()) * width;
        double dy = (knee.y() - hip.y()) * height; // dương khi hông ở cao hơn gối
        return Math.toDegrees(Math.atan2(dy, dx));
    }

    /**
     * Đoạn thẳng từ điểm dưới lên điểm trên nghiêng khỏi phương thẳng đứng bao nhiêu độ.
     * 0° = thẳng đứng, 90° = nằm ngang.
     * Dùng cho thân (hông -> vai) và cẳng chân (cổ chân -> gối).
     */
    public static double leanFromVertical(Landmark upper, Landmark lower, int width, int height) {
        double dx = Math.abs(upper.x() - lower.x()) * width;
        double dy = (lower.y() - upper.y()) * height; // dương khi điểm trên ở cao hơn
        return Math.toDegrees(Math.atan2(dx, dy));
    }

    /** Khoảng cách giữa 2 điểm, đơn vị pixel. */
    public static double distance(Landmark a, Landmark b, int width, int height) {
        return Math.hypot((a.x() - b.x()) * width, (a.y() - b.y()) * height);
    }
}
