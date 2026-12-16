package com.gympose.exercise;

import com.gympose.pose.Landmark;
import com.gympose.pose.PoseFrame;
import com.gympose.rep.Phase;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Mô phỏng cả một buổi tập bằng khung hình giả, kiểm tra SquatAnalyzer đếm đúng.
 */
class SquatAnalyzerTest {

    private static final int W = 640, H = 480;

    /**
     * Tạo một khung hình giả.
     * @param hipX      vị trí người theo chiều ngang (0..1)
     * @param leftKnee  góc gối trái (độ)
     * @param rightKnee góc gối phải (độ)
     * @param feetInFrame false = cổ chân nằm ngoài khung hình (đứng quá gần camera)
     */
    private static PoseFrame frame(double hipX, double leftKnee, double rightKnee, boolean feetInFrame) {
        List<Landmark> pts = new ArrayList<>();
        for (int i = 0; i < 33; i++) pts.add(new Landmark(0.5, 0.3, 0, 0.9));
        setLeg(pts, PoseFrame.LEFT_HIP, PoseFrame.LEFT_KNEE, PoseFrame.LEFT_ANKLE, hipX, leftKnee, feetInFrame);
        setLeg(pts, PoseFrame.RIGHT_HIP, PoseFrame.RIGHT_KNEE, PoseFrame.RIGHT_ANKLE, hipX, rightKnee, feetInFrame);
        return new PoseFrame(0, W, H, pts);
    }

    // Đặt hông, gối, cổ chân sao cho góc tại gối đúng bằng kneeAngle
    private static void setLeg(List<Landmark> pts, int hip, int knee, int ankle,
                               double x, double kneeAngle, boolean feetInFrame) {
        double kx = x * W, ky = 0.55 * H, len = 0.25 * H;
        double t = Math.toRadians(kneeAngle);
        pts.set(knee, new Landmark(kx / W, ky / H, 0, 0.9));
        pts.set(hip, new Landmark((kx + len * Math.sin(t)) / W, (ky + len * Math.cos(t)) / H, 0, 0.9));
        double ankleY = feetInFrame ? (ky + len) / H : 1.2; // 1.2 = ngoài khung hình
        pts.set(ankle, new Landmark(kx / W, ankleY, 0, 0.9));
    }

    private static void repeat(SquatAnalyzer a, int times, PoseFrame f) {
        for (int i = 0; i < times; i++) a.analyze(f);
    }

    // Một lần squat: đi xuống tới bottom rồi đi lên, mỗi chiều 20 khung
    private static void squat(SquatAnalyzer a, double bottom) {
        for (int i = 0; i <= 20; i++) {
            double ang = 172 - (172 - bottom) * i / 20;
            a.analyze(frame(0.6, ang, ang, true));
        }
        repeat(a, 8, frame(0.6, bottom, bottom, true));
        for (int i = 0; i <= 20; i++) {
            double ang = bottom + (172 - bottom) * i / 20;
            a.analyze(frame(0.6, ang, ang, true));
        }
    }

    @Test
    void dungDayKhoiGhe_diLuiRa_roiSquat2Lan_dem2() {
        SquatAnalyzer a = new SquatAnalyzer();

        // 1. Ngồi trên ghế, sát camera, chân ra ngoài khung hình
        repeat(a, 30, frame(0.3, 90, 90, false));

        // 2. Đứng dậy (vẫn sát camera)
        for (int i = 0; i <= 15; i++) a.analyze(frame(0.3, 90 + 80.0 * i / 15, 90 + 80.0 * i / 15, false));

        // 3. Bước lùi ra xa: người di chuyển ngang, 2 chân thay nhau co gối sâu
        for (int i = 0; i < 60; i++) {
            double s = Math.sin(i * Math.PI / 10);
            double left = 170 - 75 * Math.max(0, s);
            double right = 170 - 75 * Math.max(0, -s);
            a.analyze(frame(0.3 + 0.3 * i / 60, left, right, true));
        }
        assertEquals(0, a.reps(), "Đứng dậy và bước đi không được tính là squat");

        // 4. Đứng yên 1 giây để bắt đầu
        repeat(a, 35, frame(0.6, 172, 172, true));
        assertEquals(Phase.TOP, a.phase());

        // 5. Squat 2 lần thật
        squat(a, 85);
        squat(a, 85);
        assertEquals(2, a.reps());

        // 6. Đi ra khỏi khung hình rồi quay lại: không đếm thêm, phải chờ đứng yên lại
        repeat(a, 40, frame(0.6, 172, 172, false));
        assertEquals(Phase.WAITING, a.phase());
        assertEquals(2, a.reps());
    }

    @Test
    void xuongNuaChung_khongDem() {
        SquatAnalyzer a = new SquatAnalyzer();
        repeat(a, 35, frame(0.6, 172, 172, true));
        squat(a, 125);
        assertEquals(0, a.reps());
    }
}
