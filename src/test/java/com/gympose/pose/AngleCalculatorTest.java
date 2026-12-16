package com.gympose.pose;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Kiểm tra công thức tính góc với các trường hợp biết trước đáp án.
 */
class AngleCalculatorTest {

    private static Landmark p(double x, double y) {
        return new Landmark(x, y, 0, 1);
    }

    @Test
    void chanDuoiThang_goc180() {
        // hông, gối, cổ chân thẳng hàng theo chiều dọc
        double angle = AngleCalculator.angleAt(p(0.5, 0.2), p(0.5, 0.5), p(0.5, 0.8), 100, 100);
        assertEquals(180, angle, 0.01);
    }

    @Test
    void gapVuong_goc90() {
        // hông nằm ngang bên trái gối, cổ chân thẳng dưới gối
        double angle = AngleCalculator.angleAt(p(0.2, 0.5), p(0.5, 0.5), p(0.5, 0.8), 100, 100);
        assertEquals(90, angle, 0.01);
    }

    @Test
    void khungHinhKhongVuong_vanTinhDung() {
        // Khung 640x480. Tính ra pixel: hông (128,240), gối (320,240), cổ chân (320,384) -> vuông góc
        double angle = AngleCalculator.angleAt(p(0.2, 0.5), p(0.5, 0.5), p(0.5, 0.8), 640, 480);
        assertEquals(90, angle, 0.01);
    }

    @Test
    void haiDiemTrungNhau_tra0() {
        double angle = AngleCalculator.angleAt(p(0.5, 0.5), p(0.5, 0.5), p(0.5, 0.8), 100, 100);
        assertEquals(0, angle);
    }
}
