package com.gympose.rep;

/**
 * Làm mượt một dãy số bị rung bằng trung bình trượt hàm mũ (EMA).
 * Công thức: giá trị mới = alpha * số đo mới + (1 - alpha) * giá trị cũ.
 * alpha nhỏ thì mượt hơn nhưng phản ứng chậm hơn; alpha lớn thì ngược lại.
 */
public class EmaFilter {

    private final double alpha;
    private Double value; // null nghĩa là chưa có số đo nào

    public EmaFilter(double alpha) {
        if (alpha <= 0 || alpha > 1) {
            throw new IllegalArgumentException("alpha phải nằm trong (0, 1]");
        }
        this.alpha = alpha;
    }

    /** Đưa vào một số đo mới, trả về giá trị đã làm mượt. */
    public double update(double measurement) {
        if (value == null) {
            value = measurement; // số đo đầu tiên: lấy luôn
        } else {
            value = alpha * measurement + (1 - alpha) * value;
        }
        return value;
    }

    /** Xóa giá trị cũ, số đo tiếp theo sẽ được lấy luôn. */
    public void reset() {
        value = null;
    }
}
