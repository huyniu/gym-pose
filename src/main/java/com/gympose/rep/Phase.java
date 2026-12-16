package com.gympose.rep;

/**
 * Các giai đoạn của một lần tập.
 * Với squat: TOP = đứng thẳng, BOTTOM = ngồi xuống đáy.
 */
public enum Phase {
    WAITING,    // chưa bắt đầu: chờ người tập đứng thẳng lần đầu
    TOP,        // ở vị trí cao nhất (đứng thẳng)
    GOING_DOWN, // đang đi xuống
    BOTTOM,     // đã xuống tới đáy
    GOING_UP    // đang đi lên
}
