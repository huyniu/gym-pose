package com.gympose.rep;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReadyDetectorTest {

    private static ReadyDetector newDetector() {
        return new ReadyDetector(160, 30, 0.05);
    }

    @Test
    void dungYenDu30Khung_sanSang() {
        ReadyDetector d = newDetector();
        boolean ready = false;
        for (int i = 0; i < 30; i++) ready = d.update(true, 172, 0.5);
        assertTrue(ready);
    }

    @Test
    void chua_du30Khung_chuaSanSang() {
        ReadyDetector d = newDetector();
        boolean ready = false;
        for (int i = 0; i < 29; i++) ready = d.update(true, 172, 0.5);
        assertFalse(ready);
    }

    @Test
    void dangDiChuyen_khongSanSang() {
        ReadyDetector d = newDetector();
        boolean ready = false;
        for (int i = 0; i < 100; i++) ready = d.update(true, 172, 0.2 + i * 0.01); // hông trôi dần sang ngang
        assertFalse(ready);
    }

    @Test
    void coGoiGiuaChung_demLaiTuDau() {
        ReadyDetector d = newDetector();
        for (int i = 0; i < 20; i++) d.update(true, 172, 0.5);
        d.update(true, 130, 0.5); // co gối 1 khung
        boolean ready = false;
        for (int i = 0; i < 20; i++) ready = d.update(true, 172, 0.5);
        assertFalse(ready, "Sau khi co gối phải đứng yên lại đủ 30 khung");
    }

    @Test
    void khongThayRo_khongSanSang() {
        ReadyDetector d = newDetector();
        boolean ready = false;
        for (int i = 0; i < 50; i++) ready = d.update(false, 172, 0.5);
        assertFalse(ready);
    }
}
