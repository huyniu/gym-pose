package com.gympose.rep;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Kiểm tra bộ đếm bằng các dãy góc giả lập.
 * Ngưỡng dùng trong test: đứng >= 160°, đáy <= 100°, vùng đệm 10°.
 */
class RepCounterTest {

    private static RepCounter newCounter() {
        return new RepCounter(160, 100, 10);
    }

    private static void feed(RepCounter counter, double... angles) {
        for (double a : angles) counter.update(a);
    }

    @Test
    void motLanSquatDayDu_dem1() {
        RepCounter c = newCounter();
        feed(c, 175, 150, 120, 95, 90, 95, 120, 150, 170);
        assertEquals(1, c.reps());
        assertEquals(Phase.TOP, c.phase());
    }

    @Test
    void haiLanSquat_dem2() {
        RepCounter c = newCounter();
        feed(c, 175, 130, 90, 130, 170, 130, 90, 130, 170);
        assertEquals(2, c.reps());
    }

    @Test
    void xuongNuaChung_khongDem() {
        RepCounter c = newCounter();
        feed(c, 175, 140, 120, 110, 120, 140, 170); // không xuống tới 100°
        assertEquals(0, c.reps());
    }

    @Test
    void gocRungQuanhNguongDay_vanChiDem1() {
        RepCounter c = newCounter();
        // Ở đáy, góc rung qua lại quanh 100° do điểm khớp bị nhiễu
        feed(c, 175, 130, 99, 103, 98, 104, 99, 102, 130, 170);
        assertEquals(1, c.reps());
    }

    @Test
    void gocRungQuanhNguongTren_khongDemThem() {
        RepCounter c = newCounter();
        feed(c, 175, 90, 170);                 // 1 lần thật
        feed(c, 158, 162, 157, 161, 159, 163); // đứng yên nhưng góc rung quanh 160°
        assertEquals(1, c.reps());
    }

    @Test
    void matKhungHinh_gocNhayLon_vanDemDung() {
        RepCounter c = newCounter();
        feed(c, 175, 90, 170); // mỗi bước nhảy qua nhiều trạng thái cùng lúc
        assertEquals(1, c.reps());
    }

    @Test
    void batDauKhiDangNgoi_khongDemNham() {
        RepCounter c = newCounter();
        feed(c, 90, 95, 130, 170); // đang ngồi rồi đứng dậy: chưa phải 1 lần tập
        assertEquals(0, c.reps());
        feed(c, 130, 90, 130, 170); // giờ mới tập thật
        assertEquals(1, c.reps());
    }
}
