package com.gympose.rep;

/**
 * Quyết định khi nào người tập đã vào vị trí và sẵn sàng để bắt đầu đếm.
 *
 * Điều kiện: trong framesNeeded khung hình liên tiếp, người tập phải
 *  - thấy rõ toàn bộ chân (valid),
 *  - đứng thẳng (góc >= topAngle),
 *  - đứng yên tại chỗ (hông không di chuyển quá maxMove theo chiều ngang).
 *
 * Nhờ vậy, lúc đứng dậy khỏi ghế hay bước đi để lùi ra xa không bị đếm.
 */
public class ReadyDetector {

    private final double topAngle;
    private final int framesNeeded;
    private final double maxMove; // tỉ lệ khung hình, vd 0.05 = 5% chiều ngang

    private int streak = 0;      // số khung hình liên tiếp đạt điều kiện
    private double anchorX;      // vị trí hông lúc bắt đầu chuỗi

    public ReadyDetector(double topAngle, int framesNeeded, double maxMove) {
        this.topAngle = topAngle;
        this.framesNeeded = framesNeeded;
        this.maxMove = maxMove;
    }

    /**
     * @param valid thấy rõ chân và chân nằm trong khung hình
     * @param angle góc gối
     * @param hipX  vị trí hông theo chiều ngang (0..1)
     * @return true nếu đã sẵn sàng
     */
    public boolean update(boolean valid, double angle, double hipX) {
        if (!valid || angle < topAngle) {
            streak = 0; // hỏng điều kiện: đếm lại từ đầu
            return false;
        }
        if (streak == 0 || Math.abs(hipX - anchorX) > maxMove) {
            // Bắt đầu chuỗi mới (hoặc người đã di chuyển: bắt đầu lại tại vị trí mới)
            anchorX = hipX;
            streak = 1;
        } else {
            streak++;
        }
        return streak >= framesNeeded;
    }

    /** Số phần trăm đã đứng yên được, để hiện lên màn hình (0..100). */
    public int progressPercent() {
        return Math.min(100, streak * 100 / framesNeeded);
    }

    public void reset() {
        streak = 0;
    }
}
