package com.gympose.rep;

/**
 * Đếm số lần tập dựa trên góc khớp, bằng máy trạng thái:
 * TOP -> GOING_DOWN -> BOTTOM -> GOING_UP -> TOP = +1 lần.
 *
 * Chống nhiễu bằng "vùng đệm" (margin): phải vượt ngưỡng thêm một khoảng mới
 * đổi trạng thái, để góc rung qua lại quanh ngưỡng không bị đếm thành nhiều lần.
 *
 * Class này không biết gì về squat: chỉ cần một góc và 2 ngưỡng, nên dùng lại
 * được cho push-up và bicep curl (góc khuỷu tay).
 */
public class RepCounter {

    private final double topAngle;    // góc từ mức này trở lên = đứng thẳng
    private final double bottomAngle; // góc từ mức này trở xuống = đã xuống đủ sâu
    private final double margin;      // vùng đệm chống rung

    private Phase phase = Phase.WAITING;
    private int reps = 0;

    public RepCounter(double topAngle, double bottomAngle, double margin) {
        if (bottomAngle + margin >= topAngle - margin) {
            throw new IllegalArgumentException("Ngưỡng trên và ngưỡng dưới quá gần nhau");
        }
        this.topAngle = topAngle;
        this.bottomAngle = bottomAngle;
        this.margin = margin;
    }

    /** Đưa vào góc của khung hình hiện tại, trả về trạng thái mới. */
    public Phase update(double angle) {
        // Nếu mất vài khung hình, góc có thể nhảy một bước lớn (vd 175° -> 90°).
        // Lặp lại cho tới khi trạng thái đứng yên, để đi qua đủ các bước ở giữa.
        Phase before;
        do {
            before = phase;
            step(angle);
        } while (phase != before);
        return phase;
    }

    // Chuyển tối đa 1 trạng thái
    private void step(double angle) {
        switch (phase) {
            case WAITING -> {
                // Chỉ bắt đầu đếm khi người tập đã đứng thẳng một lần.
                // Nếu không, người đang ngồi rồi đứng dậy sẽ bị đếm nhầm 1 lần.
                if (angle >= topAngle) phase = Phase.TOP;
            }
            case TOP -> {
                if (angle < topAngle - margin) phase = Phase.GOING_DOWN;
            }
            case GOING_DOWN -> {
                if (angle <= bottomAngle) phase = Phase.BOTTOM;
                else if (angle >= topAngle) phase = Phase.TOP; // xuống nửa chừng rồi đứng lên: không tính
            }
            case BOTTOM -> {
                if (angle > bottomAngle + margin) phase = Phase.GOING_UP;
            }
            case GOING_UP -> {
                if (angle >= topAngle) {
                    phase = Phase.TOP;
                    reps++; // đã đi đủ một vòng
                } else if (angle <= bottomAngle) {
                    phase = Phase.BOTTOM; // lên nửa chừng rồi xuống lại
                }
            }
        }
    }

    /** Quay về trạng thái chờ (vd người tập đi ra khỏi khung hình). Giữ nguyên số lần đã đếm. */
    public void reset() {
        phase = Phase.WAITING;
    }

    public Phase phase() {
        return phase;
    }

    public int reps() {
        return reps;
    }
}
