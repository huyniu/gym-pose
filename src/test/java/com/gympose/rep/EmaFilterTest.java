package com.gympose.rep;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EmaFilterTest {

    @Test
    void soDauTien_layLuon() {
        EmaFilter f = new EmaFilter(0.3);
        assertEquals(100, f.update(100), 0.001);
    }

    @Test
    void tinhDungCongThuc() {
        EmaFilter f = new EmaFilter(0.3);
        f.update(100);
        // 0.3 * 200 + 0.7 * 100 = 130
        assertEquals(130, f.update(200), 0.001);
    }

    @Test
    void mot_khungHinhNhieu_biGiamBotNhieu() {
        EmaFilter f = new EmaFilter(0.3);
        for (int i = 0; i < 10; i++) f.update(170);
        double afterSpike = f.update(100); // 1 khung hình bị nhảy sai xuống 100°
        assertTrue(afterSpike > 145, "Chỉ 1 khung nhiễu thì không được kéo góc tụt xuống sâu");
    }
}
