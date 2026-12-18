// 1. Lấy thư viện MediaPipe từ CDN (ghi rõ phiên bản để không tự đổi)
import { PoseLandmarker, FilesetResolver, DrawingUtils }
    from "https://cdn.jsdelivr.net/npm/@mediapipe/tasks-vision@0.10.14";

const video = document.getElementById("video");
const canvas = document.getElementById("canvas");
const ctx = canvas.getContext("2d");
const startBtn = document.getElementById("startBtn");
const statusEl = document.getElementById("status");
const drawer = new DrawingUtils(ctx);

let poseLandmarker;

// Mở kết nối WebSocket tới Spring Boot (địa chỉ khai báo trong WebSocketConfig.java)
const socket = new WebSocket(`ws://${location.host}/ws/pose`);
socket.onopen = () => console.log("Đã kết nối tới server");
socket.onclose = () => statusEl.textContent = "Mất kết nối tới server.";

// Tên tiếng Việt của các trạng thái mà Java gửi về (xem Phase.java)
const PHASE_NAMES = {
    WAITING: "Hãy đứng thẳng để bắt đầu",
    TOP: "Đứng",
    GOING_DOWN: "Đang xuống",
    BOTTOM: "Đáy",
    GOING_UP: "Đang lên"
};
const repsEl = document.getElementById("reps");
const repResultEl = document.getElementById("repResult");
const liveErrorsEl = document.getElementById("liveErrors");
let skeletonColor = "#00FF00"; // xanh = đúng, đỏ = đang sai (vòng lặp vẽ dùng biến này)

// Nhận kết quả Java gửi về và hiện lên màn hình
socket.onmessage = (event) => {
    const r = JSON.parse(event.data);
    repsEl.textContent = `${r.reps} lần (đúng ${r.correctReps})`;

    // Lỗi đang mắc ngay lúc này: tô đỏ khung xương và hiện lời nhắc
    skeletonColor = r.frameErrors.length > 0 ? "#FF0000" : "#00FF00";
    liveErrorsEl.textContent = r.frameErrors.join(" · ");

    // Quay mặt về camera: không chấm điểm được, nhắc đứng nghiêng (hiện bằng chữ to màu đỏ)
    if (r.facingCamera) {
        skeletonColor = "#FFA500"; // cam = chưa chấm điểm
        liveErrorsEl.textContent = "Hãy đứng NGHIÊNG, cho camera nhìn từ bên hông";
    }

    // Kết quả của lần tập vừa xong
    if (r.lastRepErrors.length === 0 && r.reps > 0) {
        repResultEl.innerHTML = "Lần vừa rồi: <b style='color:green'>đúng kỹ thuật</b>";
    } else if (r.lastRepErrors.length > 0) {
        const title = r.lastRepCounted ? "Lần vừa rồi có lỗi:" : "Lần vừa rồi không được tính:";
        repResultEl.innerHTML = `<b style='color:red'>${title}</b><br>` + r.lastRepErrors.join("<br>");
    }

    if (r.readyPercent < 100) {
        statusEl.textContent = `Đứng thẳng, yên tại chỗ, thấy toàn thân để bắt đầu... ${r.readyPercent}%`;
    } else if (r.visibility < 0.5) {
        statusEl.textContent = "Không thấy rõ chân. Hãy lùi ra cho camera thấy toàn thân.";
    } else {
        const side = r.side === "LEFT" ? "trái" : "phải";
        statusEl.textContent = `${PHASE_NAMES[r.phase]} | Góc gối: ${r.kneeAngle.toFixed(0)}° | Đang theo dõi chân ${side}`;
    }
};

// 2. Tải mô hình AI nhận diện tư thế.
//    Bản "full": chính xác hơn bản "lite" nhưng chậm hơn. Đổi sang vì bản lite đoán điểm gót/mũi chân
//    rung quá nhiều, không phân biệt được gót nhấc thật với gót chạm đất.
async function loadModel() {
    const vision = await FilesetResolver.forVisionTasks(
        "https://cdn.jsdelivr.net/npm/@mediapipe/tasks-vision@0.10.14/wasm");
    poseLandmarker = await PoseLandmarker.createFromOptions(vision, {
        baseOptions: {
            modelAssetPath: "https://storage.googleapis.com/mediapipe-models/pose_landmarker/pose_landmarker_full/float16/1/pose_landmarker_full.task",
            delegate: "GPU"
        },
        runningMode: "VIDEO", // xử lý liên tục từng khung hình
        numPoses: 1           // chỉ theo dõi 1 người
    });
    startBtn.disabled = false;
    startBtn.textContent = "Bật camera";
}

// 3. Bật webcam
async function startCamera() {
    const stream = await navigator.mediaDevices.getUserMedia({ video: { width: 640, height: 480 } });
    video.srcObject = stream;
    video.onloadeddata = () => requestAnimationFrame(loop);
    startBtn.disabled = true;
}

// 4. Vòng lặp: mỗi khung hình -> AI tìm 33 điểm khớp -> vẽ lên canvas
let lastTime = -1;
function loop() {
    if (video.currentTime !== lastTime) {
        lastTime = video.currentTime;
        const result = poseLandmarker.detectForVideo(video, performance.now());

        ctx.clearRect(0, 0, canvas.width, canvas.height);
        if (result.landmarks.length > 0) {
            const points = result.landmarks[0]; // 33 điểm của người đầu tiên
            drawer.drawConnectors(points, PoseLandmarker.POSE_CONNECTIONS, { color: skeletonColor, lineWidth: 3 });
            drawer.drawLandmarks(points, { color: "#FFFFFF", radius: 3 });

            // Gửi 33 điểm lên server dưới dạng JSON (chỉ gửi tọa độ, không gửi hình)
            if (socket.readyState === WebSocket.OPEN) {
                socket.send(JSON.stringify({
                    timestamp: Date.now(),
                    width: video.videoWidth,   // kích thước thật của khung hình,
                    height: video.videoHeight, // Java cần để tính góc cho đúng
                    landmarks: points
                }));
            }
        } else {
            statusEl.textContent = "Không thấy người trong khung hình.";
        }
    }
    requestAnimationFrame(loop); // gọi lại ở khung hình tiếp theo
}

startBtn.addEventListener("click", () => startCamera().catch(e => statusEl.textContent = "Lỗi camera: " + e.message));
loadModel().catch(e => statusEl.textContent = "Lỗi tải mô hình: " + e.message);
