package com.gympose.pose;

import java.util.List;

/**
 * Dữ liệu của một khung hình mà trình duyệt gửi lên.
 * timestamp: thời điểm chụp khung hình (mili giây).
 * width, height: kích thước khung hình (pixel), cần để tính góc cho đúng.
 * landmarks: danh sách 33 điểm khớp, theo đúng thứ tự của MediaPipe.
 */
public record PoseFrame(long timestamp, int width, int height, List<Landmark> landmarks) {

    // Số thứ tự các điểm khớp hay dùng (theo tài liệu MediaPipe)
    public static final int LEFT_SHOULDER = 11;
    public static final int RIGHT_SHOULDER = 12;
    public static final int LEFT_HIP = 23;
    public static final int RIGHT_HIP = 24;
    public static final int LEFT_KNEE = 25;
    public static final int RIGHT_KNEE = 26;
    public static final int LEFT_ANKLE = 27;
    public static final int RIGHT_ANKLE = 28;
    public static final int LEFT_HEEL = 29;
    public static final int RIGHT_HEEL = 30;
    public static final int LEFT_FOOT_INDEX = 31;  // mũi bàn chân trái
    public static final int RIGHT_FOOT_INDEX = 32; // mũi bàn chân phải
}
