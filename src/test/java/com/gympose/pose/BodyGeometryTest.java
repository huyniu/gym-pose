package com.gympose.pose;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BodyGeometryTest {

    private static Landmark p(double x, double y) {
        return new Landmark(x, y, 0, 1);
    }

    @Test
    void dui_dungThang_90do() {
        assertEquals(90, BodyGeometry.thighAboveHorizontal(p(0.5, 0.3), p(0.5, 0.6), 100, 100), 0.01);
    }

    @Test
    void dui_songSong_0do() {
        assertEquals(0, BodyGeometry.thighAboveHorizontal(p(0.3, 0.6), p(0.5, 0.6), 100, 100), 0.01);
    }

    @Test
    void dui_hongThapHonGoi_soAm() {
        assertEquals(-45, BodyGeometry.thighAboveHorizontal(p(0.3, 0.8), p(0.5, 0.6), 100, 100), 0.01);
    }

    @Test
    void than_thangDung_0do() {
        assertEquals(0, BodyGeometry.leanFromVertical(p(0.5, 0.2), p(0.5, 0.5), 100, 100), 0.01);
    }

    @Test
    void than_nghieng45do() {
        assertEquals(45, BodyGeometry.leanFromVertical(p(0.6, 0.4), p(0.5, 0.5), 100, 100), 0.01);
    }

    @Test
    void khungHinhKhongVuong_tinhTheoPixel() {
        // 640x480: dx = 0.1*640 = 64px, dy = 64/480 = 0.1333 -> 64px -> nghiêng 45°
        assertEquals(45, BodyGeometry.leanFromVertical(p(0.6, 0.5 - 64.0 / 480), p(0.5, 0.5), 640, 480), 0.01);
    }
}
