package com.gympose.exercise.squat;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Kiểm tra bộ bắt lỗi bằng số đo đưa vào trực tiếp (không cần ảnh).
 * Ngưỡng mặc định: đùi <= 10° trên phương ngang, thân hơn cẳng chân <= 20°, gót <= 10%.
 */
class SquatFormCheckerTest {

    private final SquatFormChecker checker = new SquatFormChecker(SquatThresholds.defaults());

    // Một lần squat: đùi đi từ 80° xuống `deepestThigh` rồi lên lại; thân và gót cố định
    private Set<SquatError> rep(double deepestThigh, double trunkOverTibia, double heelRise) {
        for (int i = 0; i <= 20; i++) {
            double thigh = 80 - (80 - deepestThigh) * i / 20;
            checker.onFrame(new SquatMeasurements(thigh, trunkOverTibia, heelRise), true);
        }
        for (int i = 0; i < 10; i++) {
            checker.onFrame(new SquatMeasurements(deepestThigh, trunkOverTibia, heelRise), true);
        }
        return checker.finishRep().errors();
    }

    @Test
    void squatDung_khongLoi() {
        assertTrue(rep(-5, 10.0, 0.0).isEmpty());
    }

    @Test
    void duiChuaSongSong_loiS1() {
        assertEquals(Set.of(SquatError.NOT_DEEP_ENOUGH), rep(25, 10.0, 0.0));
    }

    @Test
    void thanDoVeTruoc_loiS3() {
        assertEquals(Set.of(SquatError.TRUNK_TOO_FORWARD), rep(-5, 35.0, 0.0));
    }

    @Test
    void gotNhacLen_loiS4() {
        assertEquals(Set.of(SquatError.HEEL_LIFT), rep(-5, 10.0, 0.4)); // 0,2 giờ là mức rung bình thường, không còn tính là lỗi
    }

    @Test
    void nhieuLoiCungLuc() {
        assertEquals(Set.of(SquatError.NOT_DEEP_ENOUGH, SquatError.TRUNK_TOO_FORWARD, SquatError.HEEL_LIFT),
                rep(30, 40.0, 0.40));
    }

    @Test
    void khongThayVaiVaGot_boQuaLuatDo() {
        for (int i = 0; i < 30; i++) checker.onFrame(new SquatMeasurements(-5, null, null), true);
        assertTrue(checker.finishRep().errors().isEmpty(), "Không đo được thì không được báo lỗi");
    }

    @Test
    void nhieu2KhungHinh_khongTinhLoi() {
        // 2 khung hình bị nhiễu nhảy lên 60°: sau khi làm mượt vẫn dưới 5 khung tối thiểu, nên không tính lỗi
        for (int i = 0; i < 20; i++) checker.onFrame(new SquatMeasurements(-5, 10.0, 0.0), true);
        for (int i = 0; i < 2; i++) checker.onFrame(new SquatMeasurements(-5, 60.0, 0.0), true);
        for (int i = 0; i < 20; i++) checker.onFrame(new SquatMeasurements(-5, 10.0, 0.0), true);
        assertTrue(checker.finishRep().errors().isEmpty());
    }

    @Test
    void loiCuaLanTruoc_khongAnhHuongLanSau() {
        rep(30, 40.0, 0.40);                  // lần 1 sai hết
        assertTrue(rep(-5, 10.0, 0.0).isEmpty()); // lần 2 đúng
    }
}
