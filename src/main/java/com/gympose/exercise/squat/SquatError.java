package com.gympose.exercise.squat;

/**
 * Các lỗi kỹ thuật squat phát hiện được từ góc quay bên hông.
 * Mã S1, S3, S4 khớp với bảng trong docs/nguong-ky-thuat.md.
 */
public enum SquatError {

    NOT_DEEP_ENOUGH("S1", "Chưa đủ sâu: hạ người tới khi đùi song song mặt đất"),
    TRUNK_TOO_FORWARD("S3", "Thân đổ về trước quá nhiều: giữ ngực thẳng, thân song song cẳng chân"),
    HEEL_LIFT("S4", "Gót chân nhấc lên: giữ cả bàn chân chạm đất");

    private final String code;
    private final String message;

    SquatError(String code, String message) {
        this.code = code;
        this.message = message;
    }

    public String code() {
        return code;
    }

    public String message() {
        return message;
    }
}
