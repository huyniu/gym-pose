package com.gympose.exercise.squat;

import com.gympose.pose.Landmark;
import com.gympose.pose.PoseFrame;
import com.gympose.rep.Phase;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Mô phỏng cả một buổi tập bằng khung hình giả, kiểm tra SquatAnalyzer đếm và bắt lỗi đúng.
 */
class SquatAnalyzerTest {

    private static final int W = 640, H = 480;
    private static final double LEN = 0.25 * H; // chiều dài đùi = cẳng chân = thân (pixel), cho đơn giản

    /**
     * Tạo một khung hình giả: cẳng chân thẳng đứng, đùi tạo với cẳng chân góc kneeAngle.
     *
     * @param hipX        vị trí người theo chiều ngang (0..1)
     * @param leftKnee    góc gối trái (độ)
     * @param rightKnee   góc gối phải (độ)
     * @param trunkLean   thân nghiêng khỏi phương thẳng đứng bao nhiêu độ
     * @param heelLift    gót nhấc lên bao nhiêu (tỉ lệ chiều dài cẳng chân)
     * @param feetInFrame false = cổ chân và gót nằm ngoài khung hình (đứng quá gần camera)
     */
    private static PoseFrame frame(double hipX, double leftKnee, double rightKnee,
                                   double trunkLean, double heelLift, boolean feetInFrame) {
        List<Landmark> pts = new ArrayList<>();
        for (int i = 0; i < 33; i++) pts.add(new Landmark(0.5, 0.3, 0, 0.9));
        setSide(pts, PoseFrame.LEFT_SHOULDER, PoseFrame.LEFT_HIP, PoseFrame.LEFT_KNEE, PoseFrame.LEFT_ANKLE,
                PoseFrame.LEFT_HEEL, PoseFrame.LEFT_FOOT_INDEX, hipX, leftKnee, trunkLean, heelLift, feetInFrame);
        setSide(pts, PoseFrame.RIGHT_SHOULDER, PoseFrame.RIGHT_HIP, PoseFrame.RIGHT_KNEE, PoseFrame.RIGHT_ANKLE,
                PoseFrame.RIGHT_HEEL, PoseFrame.RIGHT_FOOT_INDEX, hipX, rightKnee, trunkLean, heelLift, feetInFrame);
        return new PoseFrame(0, W, H, pts);
    }

    private static final int[] LEFT_POINTS = {PoseFrame.LEFT_SHOULDER, PoseFrame.LEFT_HIP, PoseFrame.LEFT_KNEE,
            PoseFrame.LEFT_ANKLE, PoseFrame.LEFT_HEEL, PoseFrame.LEFT_FOOT_INDEX};
    private static final int[] RIGHT_POINTS = {PoseFrame.RIGHT_SHOULDER, PoseFrame.RIGHT_HIP, PoseFrame.RIGHT_KNEE,
            PoseFrame.RIGHT_ANKLE, PoseFrame.RIGHT_HEEL, PoseFrame.RIGHT_FOOT_INDEX};

    /**
     * Giống tình huống thật khi đứng nghiêng: chân trái gần camera (z âm),
     * chân phải bị che (z dương) nên AI đoán vị trí nhảy lung tung nhưng vẫn báo "thấy rõ" 0.95.
     * Bàn chân gần camera cũng rung lên xuống vài pixel (gót và mũi chân rung cùng nhau).
     */
    private static PoseFrame nearFarFrame(PoseFrame clean, java.util.Random rnd) {
        List<Landmark> pts = new ArrayList<>(clean.landmarks());
        double shake = (rnd.nextDouble() - 0.5) * 16 / H; // bàn chân rung ±8 pixel
        for (int i : LEFT_POINTS) {
            Landmark l = pts.get(i);
            boolean foot = i == PoseFrame.LEFT_ANKLE || i == PoseFrame.LEFT_HEEL || i == PoseFrame.LEFT_FOOT_INDEX;
            pts.set(i, new Landmark(l.x(), l.y() + (foot ? shake : 0), -0.2, 0.9));
        }
        for (int i : RIGHT_POINTS) {
            Landmark l = pts.get(i);
            // AI còn báo chân bị che "thấy rõ" CAO HƠN chân trước: chọn theo visibility sẽ chọn nhầm
            pts.set(i, new Landmark(l.x() + (rnd.nextDouble() - 0.5) * 0.2, l.y() + (rnd.nextDouble() - 0.5) * 0.2,
                    0.2, 0.95));
        }
        return new PoseFrame(0, W, H, pts);
    }

    private static PoseFrame frame(double hipX, double knee, boolean feetInFrame) {
        return frame(hipX, knee, knee, 10, 0, feetInFrame);
    }

    private static void setSide(List<Landmark> pts, int shoulder, int hip, int knee, int ankle, int heel, int toe,
                                double x, double kneeAngle, double trunkLean, double heelLift, boolean feetInFrame) {
        double kx = x * W, ky = 0.55 * H;
        double t = Math.toRadians(kneeAngle);
        double hx = kx + LEN * Math.sin(t), hy = ky + LEN * Math.cos(t);
        double l = Math.toRadians(trunkLean);
        pts.set(knee, lm(kx, ky));
        pts.set(hip, lm(hx, hy));
        pts.set(shoulder, lm(hx + LEN * Math.sin(l), hy - LEN * Math.cos(l)));
        if (feetInFrame) {
            pts.set(ankle, lm(kx, ky + LEN));
            pts.set(heel, lm(kx - 15, ky + LEN + 10 - heelLift * LEN));
            pts.set(toe, lm(kx + 30, ky + LEN + 12)); // mũi chân luôn chạm đất
        } else {
            pts.set(ankle, new Landmark(kx / W, 1.2, 0, 0.9));
            pts.set(heel, new Landmark(kx / W, 1.25, 0, 0.9));
            pts.set(toe, new Landmark(kx / W, 1.25, 0, 0.9));
        }
    }

    private static Landmark lm(double px, double py) {
        return new Landmark(px / W, py / H, 0, 0.9);
    }

    private static void repeat(SquatAnalyzer a, int times, PoseFrame f) {
        for (int i = 0; i < times; i++) a.analyze(f);
    }

    private static void standStill(SquatAnalyzer a) {
        repeat(a, 35, frame(0.6, 172, true));
    }

    /**
     * Một lần squat: đi xuống tới góc gối `bottom` rồi lên lại, mỗi chiều 20 khung.
     * Thân nghiêng và gót nhấc tăng dần theo độ sâu, đạt giá trị cho trước ở đáy.
     */
    private static SquatFeedback squat(SquatAnalyzer a, double bottom, double trunkAtBottom, double heelAtBottom) {
        SquatFeedback last = null;
        for (int i = 0; i <= 20; i++) last = a.analyze(step(i / 20.0, bottom, trunkAtBottom, heelAtBottom));
        for (int i = 0; i < 8; i++) last = a.analyze(step(1, bottom, trunkAtBottom, heelAtBottom));
        for (int i = 20; i >= 0; i--) last = a.analyze(step(i / 20.0, bottom, trunkAtBottom, heelAtBottom));
        return last;
    }

    private static PoseFrame step(double depth, double bottom, double trunk, double heel) {
        double knee = 172 - (172 - bottom) * depth;
        return frame(0.6, knee, knee, 10 + (trunk - 10) * depth, heel * depth, true);
    }

    @Test
    void dungDayKhoiGhe_diLuiRa_roiSquat2Lan_dem2() {
        SquatAnalyzer a = new SquatAnalyzer();

        // 1. Ngồi trên ghế, sát camera, chân ra ngoài khung hình
        repeat(a, 30, frame(0.3, 90, false));

        // 2. Đứng dậy (vẫn sát camera)
        for (int i = 0; i <= 15; i++) a.analyze(frame(0.3, 90 + 80.0 * i / 15, false));

        // 3. Bước lùi ra xa: người di chuyển ngang, 2 chân thay nhau co gối sâu
        for (int i = 0; i < 60; i++) {
            double s = Math.sin(i * Math.PI / 10);
            double left = 170 - 75 * Math.max(0, s);
            double right = 170 - 75 * Math.max(0, -s);
            a.analyze(frame(0.3 + 0.3 * i / 60, left, right, 10, 0, true));
        }
        assertEquals(0, a.reps(), "Đứng dậy và bước đi không được tính là squat");

        // 4. Đứng yên 1 giây để bắt đầu
        standStill(a);
        assertEquals(Phase.TOP, a.phase());

        // 5. Squat 2 lần thật
        squat(a, 75, 10, 0);
        squat(a, 75, 10, 0);
        assertEquals(2, a.reps());

        // 6. Đi ra khỏi khung hình rồi quay lại: không đếm thêm, phải chờ đứng yên lại
        repeat(a, 40, frame(0.6, 172, false));
        assertEquals(Phase.WAITING, a.phase());
        assertEquals(2, a.reps());
    }

    @Test
    void squatSauDung_khongLoi() {
        SquatAnalyzer a = new SquatAnalyzer();
        standStill(a);
        SquatFeedback f = squat(a, 75, 10, 0); // gối 75° -> đùi thấp hơn phương ngang 15°
        assertEquals(1, f.reps());
        assertEquals(1, f.correctReps());
        assertTrue(f.lastRepErrors().isEmpty());
    }

    @Test
    void duocDemNhungChuaSongSong_baoLoiS1() {
        // Ngưỡng chặt đúng theo Myer 2014: đùi phải song song (0°), không cộng sai số
        SquatThresholds d = SquatThresholds.defaults();
        SquatThresholds strict = new SquatThresholds(d.countTopAngle(), d.countBottomAngle(), d.countMargin(),
                0, d.maxTrunkOverTibia(), d.maxHeelRise(), d.minErrorFrames());
        SquatAnalyzer a = new SquatAnalyzer(strict);
        standStill(a);
        SquatFeedback f = squat(a, 95, 10, 0); // đủ để đếm (<= 100°) nhưng đùi còn cao hơn ngang ~5°
        assertEquals(1, f.reps());
        assertEquals(0, f.correctReps());
        assertTrue(f.lastRepCounted());
        assertTrue(f.lastRepErrors().contains(SquatError.NOT_DEEP_ENOUGH.message()));
    }

    @Test
    void xuongNuaChung_khongDem_vaBaoChuaDuSau() {
        SquatAnalyzer a = new SquatAnalyzer();
        standStill(a);
        SquatFeedback f = squat(a, 125, 10, 0);
        assertEquals(0, f.reps());
        assertFalse(f.lastRepCounted());
        assertTrue(f.lastRepErrors().contains(SquatError.NOT_DEEP_ENOUGH.message()));
    }

    @Test
    void thanDoVeTruoc_baoLoiS3_vaToDoTrongLucTap() {
        SquatAnalyzer a = new SquatAnalyzer();
        standStill(a);
        // Đang ở đáy với thân nghiêng 45° (cẳng chân thẳng đứng 0°): lệch 45° > 20°
        for (int i = 0; i <= 20; i++) a.analyze(step(i / 20.0, 75, 45, 0));
        SquatFeedback atBottom = a.analyze(step(1, 75, 45, 0));
        assertTrue(atBottom.frameErrors().contains(SquatError.TRUNK_TOO_FORWARD.message()),
                "Đang sai thì khung hình hiện tại phải báo lỗi (để tô đỏ)");

        SquatFeedback f = squat(a, 75, 45, 0);
        assertTrue(f.lastRepErrors().contains(SquatError.TRUNK_TOO_FORWARD.message()));
    }

    @Test
    void chanSauBiCheNhayLoan_vanKhoaChanTruoc_demDungVaKhongBaoNhacGotSai() {
        java.util.Random rnd = new java.util.Random(42); // cố định để test lần nào chạy cũng như nhau
        SquatAnalyzer a = new SquatAnalyzer();
        SquatFeedback f = null;
        for (int i = 0; i < 40; i++) f = a.analyze(nearFarFrame(frame(0.6, 172, true), rnd));
        assertEquals("LEFT", f.side(), "Phải khóa chân gần camera (z nhỏ hơn)");

        for (int rep = 0; rep < 3; rep++) {
            for (int i = 0; i <= 20; i++) a.analyze(nearFarFrame(step(i / 20.0, 75, 10, 0), rnd));
            for (int i = 0; i < 8; i++) a.analyze(nearFarFrame(step(1, 75, 10, 0), rnd));
            for (int i = 20; i >= 0; i--) f = a.analyze(nearFarFrame(step(i / 20.0, 75, 10, 0), rnd));
        }
        assertEquals(3, f.reps());
        assertEquals(3, f.correctReps(), "Bàn chân rung không được bị báo là nhấc gót. Lỗi: " + f.lastRepErrors());
    }

    /** Quay mặt về camera: vai trái và vai phải (hông trái, hông phải) tách xa nhau theo chiều ngang. */
    private static PoseFrame facing(PoseFrame side) {
        List<Landmark> pts = new ArrayList<>(side.landmarks());
        for (int i : new int[]{PoseFrame.LEFT_SHOULDER, PoseFrame.LEFT_HIP}) {
            Landmark l = pts.get(i);
            pts.set(i, new Landmark(l.x() - 0.1, l.y(), l.z(), l.visibility()));
        }
        for (int i : new int[]{PoseFrame.RIGHT_SHOULDER, PoseFrame.RIGHT_HIP}) {
            Landmark l = pts.get(i);
            pts.set(i, new Landmark(l.x() + 0.1, l.y(), l.z(), l.visibility()));
        }
        return new PoseFrame(0, W, H, pts);
    }

    @Test
    void quayMatVeCamera_khongDemKhongChamDiem_vaNhacDungNghieng() {
        SquatAnalyzer a = new SquatAnalyzer();
        SquatFeedback f = null;
        for (int i = 0; i < 40; i++) f = a.analyze(facing(frame(0.6, 172, true)));
        assertTrue(f.facingCamera(), "Phải nhận ra đang quay mặt về camera");
        assertTrue(f.readyPercent() < 100, "Quay mặt về camera thì không được bắt đầu đếm");

        for (int rep = 0; rep < 3; rep++) {
            for (int i = 0; i <= 20; i++) f = a.analyze(facing(step(i / 20.0, 75, 10, 0)));
            for (int i = 20; i >= 0; i--) f = a.analyze(facing(step(i / 20.0, 75, 10, 0)));
        }
        assertEquals(0, f.reps());
        assertEquals(0, f.correctReps());
    }

    @Test
    void dangTapQuayMatVeCamera_khongDemThem() {
        SquatAnalyzer a = new SquatAnalyzer();
        standStill(a);
        SquatFeedback f = null;
        for (int rep = 0; rep < 2; rep++) {
            for (int i = 0; i <= 20; i++) f = a.analyze(facing(step(i / 20.0, 75, 10, 0)));
            for (int i = 20; i >= 0; i--) f = a.analyze(facing(step(i / 20.0, 75, 10, 0)));
        }
        assertTrue(f.facingCamera());
        assertEquals(0, f.reps());
    }

    @Test
    void gotNhacLen_baoLoiS4() {
        SquatAnalyzer a = new SquatAnalyzer();
        standStill(a);
        SquatFeedback f = squat(a, 75, 10, 0.40);
        assertTrue(f.lastRepErrors().contains(SquatError.HEEL_LIFT.message()));
    }
}
