# Ngưỡng kỹ thuật cho 3 bài tập (góc quay từ bên hông)

Tài liệu nền để viết bộ luật phát hiện lỗi và chương lý thuyết.
Cập nhật: 16/12/2026.

## Đọc bảng này thế nào

**Hai cách đo góc khác nhau:**
- Code của mình dùng **góc khớp**: chân hoặc tay thẳng = **180°**.
- Tài liệu khoa học thường dùng **góc gập** (flexion): thẳng = **0°**.
- Đổi qua lại: `góc khớp = 180° − góc gập`. Ví dụ gập gối 100° tương ứng góc khớp 80°.

**Mức xác minh:**
- ✅ Đã đọc được nội dung gốc (bảng hoặc tóm tắt của bài báo).
- ⚠️ Chỉ thấy qua nguồn thứ cấp hoặc chưa đọc được bản đầy đủ. **Bạn phải tự mở bài gốc để kiểm tra** trước khi đưa vào báo cáo.
- 🔧 Tài liệu chỉ mô tả bằng lời, không cho con số. Sai số cho phép sẽ **tự hiệu chỉnh trên bộ video** của mình, và phải ghi rõ trong báo cáo.

**Số thứ tự điểm khớp của MediaPipe** (dùng trong cột "Cách đo"):
vai 11/12, khuỷu 13/14, cổ tay 15/16, hông 23/24, gối 25/26, cổ chân 27/28, gót 29/30, mũi bàn chân 31/32 (trái/phải).

---

## 1. Squat

| # | Lỗi / tiêu chí | Cách đo từ bên hông | Ngưỡng | Nguồn | Xác minh |
|---|---|---|---|---|---|
| S1 | **Chưa đủ sâu** | Ở điểm thấp nhất, so độ cao của hông với gối (trục y của ảnh) | Đùi **ít nhất song song** mặt đất, tức là hông thấp bằng hoặc thấp hơn gối | Myer 2014, Bảng 1, tiêu chí 9 | ✅ |
| S2 | Độ sâu "parallel squat" tính theo góc | Góc hông–gối–cổ chân | Parallel squat gập gối khoảng **0–100°**, tức góc khớp xuống tới **khoảng 80°** | Escamilla 2001 | ✅ (bản tóm tắt) |
| S3 | **Thân đổ về trước quá nhiều** | So góc của thân (vai→hông) với góc của cẳng chân (gối→cổ chân), cả hai đo so với phương thẳng đứng | Thân phải **song song với cẳng chân** | Myer 2014, tiêu chí 3 | ✅ chỉ có lời 🔧 sai số |
| S4 | **Gót chân nhấc lên** | Độ cao của gót (29/30) so với mũi bàn chân (31/32), lấy mốc lúc đứng thẳng | **Cả bàn chân chạm đất** | Myer 2014, tiêu chí 7 | ✅ chỉ có lời 🔧 sai số |
| S5 | Gối vượt quá mũi chân | So vị trí ngang của gối (25/26) với mũi bàn chân (31/32) | Gối **không vượt quá nhiều** mũi chân | Myer 2014, tiêu chí 6 | ✅ chỉ có lời 🔧 sai số |
| S6 | Hông lên trước vai khi đứng dậy | So tốc độ đi lên của hông và vai | Hông và vai lên **cùng tốc độ** | Myer 2014, tiêu chí 10 | ✅ chỉ có lời |

**Ghi chú:**
- **S1 dùng làm luật bắt lỗi "chưa đủ sâu" tốt hơn S2**, vì Myer định nghĩa bằng vị trí đùi, đo thẳng được từ ảnh mà không phụ thuộc cách quy đổi góc.
- **S5 chỉ nên làm cảnh báo nhẹ.** Fry và cộng sự (2003) cho thấy nếu ép gối không được vượt mũi chân thì tải lên hông và lưng lại tăng ⚠️. Myer cũng chỉ ghi "không vượt quá nhiều", không cho con số.
- **Ngưỡng đếm số lần khác với ngưỡng bắt lỗi.** Bộ đếm hiện tính 1 lần khi góc gối ≤ 100° (gập 80°). Một lần squat chưa song song vẫn được **đếm**, nhưng sẽ bị **báo lỗi** S1.
- Các tiêu chí 4 và 5 của Myer (hông lệch, gối đổ vào trong) cần **quay từ phía trước**, nên **nằm ngoài phạm vi** đề tài. Ghi vào phần hạn chế.

**Đã cài đặt trong code** (`SquatThresholds.defaults()`), giá trị hiện tại:

| Luật | Giá trị theo tài liệu | Sai số đang cộng thêm 🔧 | Giá trị đang dùng |
|---|---|---|---|
| S1 đùi so với phương ngang ở đáy | 0° | +10° | ≤ 10° |
| S3 thân nghiêng hơn cẳng chân | 0° | +20° | ≤ 20° |
| S4 gót nhấc lên | 0 | 25% chiều dài cẳng chân | ≤ 0,25 |
| Lọc nhiễu | — | — | lỗi phải xuất hiện ≥ 5 khung hình trong 1 lần tập |

S5 và S6 chưa cài đặt.

**Nhật ký hiệu chỉnh** (lấy từ log "Lần #..." khi tự thử bằng webcam):

| Ngày | Luật | Dữ liệu | Thay đổi |
|---|---|---|---|
| 18/12/2026 | S4 | 4 lần squat giữ gót chạm đất, gót nhấc tối đa đo được: 0,131 – 0,191 – 0,191 – 0,207. Ngưỡng 0,10 báo nhầm 2/4 lần (lần 2 và 3) | Nâng từ 0,10 lên 0,25. **Chưa kiểm tra** với lần nhấc gót thật, cần đo lại trên bộ video thực nghiệm |
| 18/12/2026 | Đứng nghiêng | Độ xoay (khoảng cách ngang hai vai, hai hông / chiều dài thân) khi đứng nghiêng: 0,03 – 0,33 | Giữ mức 0,5 để coi là quay mặt về camera. Chưa đo khi đứng chính diện |

---

## 2. Push-up

| # | Lỗi / tiêu chí | Cách đo từ bên hông | Ngưỡng | Nguồn | Xác minh |
|---|---|---|---|---|---|
| P1 | **Hạ chưa đủ thấp** | Góc vai–khuỷu–cổ tay ở điểm thấp nhất | Khuỷu gập tới **90°**, tức góc khớp ≤ 90° | ACSM (bài test push-up) | ⚠️ thứ cấp |
| P2 | **Thân không thẳng** (hông võng hoặc nhô lên) | Góc vai–hông–cổ chân; xét hông nằm trên hay dưới đường nối vai và cổ chân | Cơ thể **thẳng một đường từ đầu tới chân** | Contreras 2012; ACSM ("straight back") | ⚠️ thứ cấp 🔧 sai số |
| P3 | Chưa duỗi hết tay ở trên | Góc khuỷu ở điểm cao nhất | Duỗi gần thẳng | Chưa tìm được nguồn có số | 🔧 |

**Ghi chú:**
- Ngưỡng 90° ở P1 lấy từ **giao thức bài test push-up của ACSM**. Mình mới thấy nó qua trang của trường đại học và ACE, **chưa đọc được sách gốc** *ACSM's Guidelines for Exercise Testing and Prescription*. Bạn cần mượn sách ở thư viện để lấy đúng số trang và số lần xuất bản.
- Freeman và cộng sự (2006) đo tải lên cột sống ở nhiều kiểu push-up. Bài này dùng được cho **chương lý thuyết**, nhưng không có ngưỡng góc.

---

## 3. Bicep curl

| # | Lỗi / tiêu chí | Cách đo từ bên hông | Ngưỡng | Nguồn | Xác minh |
|---|---|---|---|---|---|
| C1 | **Không gập hết** ở trên | Góc vai–khuỷu–cổ tay ở điểm cao nhất | Biên độ gập bình thường của khuỷu khoảng **0–150°** (các nghiên cứu báo 130–154°) | AAOS; tổng quan về biên độ khớp khuỷu | ⚠️ thứ cấp |
| C2 | **Không duỗi hết** ở dưới | Góc khuỷu ở điểm thấp nhất | Duỗi gần thẳng (gập gần 0°) | Như C1 | ⚠️ 🔧 |
| C3 | Lý do phải tập **đủ biên độ** | — | Tập đủ biên độ tăng sức mạnh nhiều hơn tập nửa biên độ (1RM tăng 25,7% so với 16,0%) | Pinto 2012 | ✅ (bản tóm tắt) |
| C4 | **Cánh tay trên đưa ra trước / đánh vai** | Góc giữa cánh tay trên (vai→khuỷu) và thân (vai→hông) | Cánh tay trên giữ yên, áp sát thân | Oliveira 2009 (vị trí vai làm thay đổi mức hoạt động của cơ nhị đầu) | ⚠️ 🔧 không có số |
| C5 | **Đung đưa thân lấy đà** | Góc nghiêng của thân (vai→hông) so với phương thẳng đứng | Thân đứng yên | Chưa tìm được nguồn có số | 🔧 |

**Ghi chú:**
- **Bicep curl là bài có ít nguồn có con số nhất.** Pinto 2012 nhiều khả năng có ghi khoảng góc của nhóm tập đủ biên độ và nhóm tập nửa biên độ trong phần Phương pháp, nhưng mình **chưa đọc được bản đầy đủ** ⚠️. Bạn cần tìm bản PDF qua thư viện trường.
- C4 và C5 cần thêm một **giáo trình kỹ thuật**, ví dụ *NSCA – Essentials of Strength Training and Conditioning* (Haff & Triplett) có phần hướng dẫn kỹ thuật curl. Đây là nguồn được chấp nhận rộng rãi để trích dẫn.

---

## Việc bạn cần làm tiếp
1. **Tự mở và đọc** các bài ✅: Myer 2014 (có bản miễn phí trên PMC), Escamilla 2001 và Pinto 2012 (phần tóm tắt). Hội đồng có thể hỏi về nội dung các bài này.
2. **Kiểm tra lại** các mục ⚠️ bằng bản gốc, đặc biệt là sách ACSM và giáo trình NSCA (mượn ở thư viện).
3. Các mục 🔧: **mức sai lệch cho phép** sẽ được hiệu chỉnh trên video tự quay. Trong báo cáo, ghi rõ: *"Tài liệu chỉ mô tả định tính; ngưỡng định lượng được xác định thực nghiệm trên tập dữ liệu của đề tài."*

## Tài liệu tham khảo

1. Escamilla RF. Knee biomechanics of the dynamic squat exercise. *Med Sci Sports Exerc.* 2001;33(1):127–141. doi:10.1097/00005768-200101000-00020. https://pubmed.ncbi.nlm.nih.gov/11194098/
2. Schoenfeld BJ. Squatting kinematics and kinetics and their application to exercise performance. *J Strength Cond Res.* 2010;24(12):3497–3506. https://pubmed.ncbi.nlm.nih.gov/20182386/
3. Myer GD, Kushner AM, Brent JL, et al. The back squat: a proposed assessment of functional deficits and technical factors that limit performance. *Strength Cond J.* 2014;36(6):4–27. doi:10.1519/SSC.0000000000000103. https://pmc.ncbi.nlm.nih.gov/articles/PMC4262933
4. Fry AC, Smith JC, Schilling BK. Effect of knee position on hip and knee torques during the barbell squat. *J Strength Cond Res.* 2003;17(4):629–633. https://pubmed.ncbi.nlm.nih.gov/14636100/ ⚠️ chưa đọc nội dung
5. Contreras B, Schoenfeld B, Mike J, et al. The biomechanics of the push-up: implications for resistance training programs. *Strength Cond J.* 2012;34(5):41–46. ⚠️ danh sách tác giả giữa các nguồn chưa khớp nhau, cần kiểm tra
6. American College of Sports Medicine. *ACSM's Guidelines for Exercise Testing and Prescription* (phần push-up test). ⚠️ cần lấy đúng số lần xuất bản và số trang. Mô tả thứ cấp: https://gustavus.edu/hes/hplab/acsmpushup.php
7. Freeman S, Karpowicz A, Gray J, McGill S. Quantifying muscle patterns and spine load during various forms of the push-up. *Med Sci Sports Exerc.* 2006. https://pubmed.ncbi.nlm.nih.gov/16540847/ ⚠️ cần kiểm tra số tập và số trang
8. Pinto RS, Gomes N, Radaelli R, Botton CE, Brown LE, Bottaro M. Effect of range of motion on muscle strength and thickness. *J Strength Cond Res.* 2012;26(8):2140–2145. https://pubmed.ncbi.nlm.nih.gov/22027847/
9. Oliveira LF, Matta TT, Alves DS, Garcia MAC, Vieira TMM. Effect of the shoulder position on the biceps brachii EMG in different dumbbell curls. *J Sports Sci Med.* 2009;8(1):24–29. https://www.jssm.org/jssm-08-24.xml-Fulltext
10. Dữ liệu tham chiếu biên độ khớp của CDC (Joint Range of Motion Study): https://archive.cdc.gov/www_cdc_gov/ncbddd/jointrom/index.html ⚠️ cần lấy bài báo gốc để trích dẫn
