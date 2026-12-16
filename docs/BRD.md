# Xây dựng hệ thống đặt hàng và chăm sóc khách hàng cho chuỗi cửa hàng cà phê trên nền tảng Zalo Mini App, tích hợp gợi ý sản phẩm và khuyến mãi cá nhân hóa

## 1. Bài toán

### 1.1. Bối cảnh
Chuỗi cà phê nhiều chi nhánh thường gặp các khó khăn sau:
- Đơn hàng, khách hàng, thực đơn, giá và khuyến mãi phân tán theo từng cửa hàng, khó quản lý thống nhất.
- Chủ chuỗi khó theo dõi doanh thu từng chi nhánh và hiệu quả của từng chương trình voucher.
- Khách muốn đặt trước để khỏi xếp hàng nhưng ít người muốn cài thêm ứng dụng riêng.
- Khách quen chưa được chăm sóc đúng mức (chưa tích điểm, chưa có ưu đãi theo hạng), chưa được gợi ý món phù hợp.
- Voucher phát đại trà, tốn chi phí mà không đúng đối tượng; chưa nhận diện được khách sắp rời bỏ hay khách giá trị cao.

Zalo có lượng người dùng lớn tại Việt Nam nên Zalo Mini App là kênh phù hợp: khách dùng ngay trong Zalo, không cần cài đặt.

### 1.2. Mục tiêu
1. Khách hàng đặt đồ uống và thanh toán trực tuyến ngay trong Zalo.
2. Chi nhánh nhận và xử lý đơn theo thời gian thực.
3. Chủ chuỗi quản lý tập trung chi nhánh, thực đơn, giá, nhân sự, khuyến mãi và xem thống kê.
4. Chăm sóc khách hàng: hồ sơ khách, tích điểm, hạng thành viên, ví, voucher, khuyến mãi.
5. Ứng dụng AI vào hai việc: **gợi ý món** ("Dành cho bạn", "Thường mua cùng") và **phân khúc khách hàng** (RFM + phân cụm) để nhắm voucher cá nhân hóa.

### 1.3. Đối tượng sử dụng

| Đối tượng | Dùng để làm gì |
|---|---|
| Khách hàng | Chọn chi nhánh, xem thực đơn, đặt hàng, thanh toán, hủy đơn, theo dõi đơn, tích điểm, dùng voucher/ví, nhận gợi ý |
| Nhân viên chi nhánh | Nhận đơn thời gian thực, cập nhật trạng thái, báo hết món, giao hàng |
| Quản lý chi nhánh | Quản lý nhân viên, món bán và giá tại chi nhánh, xem thống kê chi nhánh |
| Chủ chuỗi | Quản lý toàn chuỗi: chi nhánh, thực đơn, voucher/chiến dịch, hạng thành viên, phân khúc, thống kê |

### 1.4. Quy định nghiệp vụ chính
- Hai hình thức nhận hàng: **nhận tại cửa hàng** và **giao tận nơi** (phí giao tính theo khoảng cách).
- **Thanh toán trước** cho mọi đơn qua **Zalo Checkout SDK**; không có tiền mặt/COD.
- **Hủy đơn trong 3 phút** kể từ khi thanh toán thành công và khi đơn chưa vào trạng thái "Đang pha chế". Tiền **hoàn vào ví** trong ứng dụng, không hoàn về nguồn thanh toán gốc. Voucher/điểm đã dùng cho đơn được trả lại.
- Đơn đã thanh toán nhưng chi nhánh không thực hiện được (ví dụ hết món) cũng được hoàn vào ví.
- Ví chỉ nhận tiền hoàn và dùng để thanh toán đơn sau; không nạp từ ngoài, không rút ra. Mọi biến động ví và điểm đều có lịch sử giao dịch.
- Thực đơn dùng chung toàn chuỗi; mỗi chi nhánh bật/tắt món và điều chỉnh giá.
- Một đơn thuộc một chi nhánh; voucher chỉ áp lên tiền hàng, không áp lên phí giao.
- Điểm được cộng theo tiền hàng (không tính phí giao) khi đơn **hoàn tất**; hạng thành viên xét theo tổng chi tiêu trong một khoảng thời gian, mỗi hạng có hệ số cộng điểm và ưu đãi riêng.

---

## 2. Xác định đối tượng và chức năng hệ thống

### 2.1. Các phân hệ

| Phân hệ | Nội dung |
|---|---|
| **Đặt hàng** (Mini App khách hàng) | Đăng nhập Zalo; chọn chi nhánh theo khoảng cách; thực đơn chung, mỗi chi nhánh bật/tắt món và chỉnh giá; tùy chọn size, đường, đá, topping; giỏ hàng; nhận tại cửa hàng/giao tận nơi; thanh toán qua Checkout; hủy trong 3 phút; theo dõi trạng thái; đặt lại đơn cũ |
| **Xử lý đơn** (Mini App quản trị) | Màn hình nhận đơn thời gian thực tại chi nhánh; cập nhật trạng thái; báo hết món |
| **CRM** (trọng tâm nghiệp vụ) | Hồ sơ khách; tích điểm và hạng thành viên; voucher và khuyến mãi (theo điều kiện, theo hạng, theo phân khúc); ví hoàn tiền khi hủy đơn; lịch sử giao dịch điểm và ví |
| **AI** (trọng tâm kỹ thuật) | (1) Gợi ý món "Dành cho bạn", "Thường mua cùng", so sánh với baseline món bán chạy; (2) Phân khúc khách hàng RFM + phân cụm để nhắm voucher (khách sắp rời bỏ, khách giá trị cao) |
| **Quản trị và thống kê** | Chi nhánh, thực đơn, giá, nhân viên, phân quyền theo chi nhánh; thống kê doanh thu, số đơn, món bán chạy, hiệu quả voucher |

### 2.2. Danh sách đối tượng chính
Người dùng (khách, nhân viên, quản lý, chủ chuỗi), Vai trò, Chi nhánh, Danh mục, Sản phẩm, Nhóm tùy chọn/Tùy chọn, Sản phẩm theo chi nhánh, Địa chỉ giao, Giỏ hàng, Đơn hàng, Chi tiết đơn, Thanh toán, Ví, Giao dịch ví, Hạng thành viên, Giao dịch điểm, Voucher, Voucher của khách, Chiến dịch voucher, Phân khúc khách hàng.

### 2.3. Danh sách chức năng

| # | Chức năng | Phân hệ | Vai trò |
|---|---|---|---|
| F01 | Đăng nhập bằng Zalo, tạo/cập nhật hồ sơ | Đặt hàng | Khách |
| F02 | Quản lý địa chỉ giao | Đặt hàng | Khách |
| F03 | Xem chi nhánh gần nhất, chọn chi nhánh | Đặt hàng | Khách |
| F04 | Xem thực đơn theo chi nhánh | Đặt hàng | Khách |
| F05 | Tùy chọn món (size, đường, đá, topping) và thêm giỏ | Đặt hàng | Khách |
| F06 | Quản lý giỏ hàng | Đặt hàng | Khách |
| F07 | Áp voucher, tính tiền và phí giao | Đặt hàng/CRM | Khách |
| F08 | Tạo đơn và thanh toán qua Checkout | Đặt hàng | Khách |
| F09 | Hủy đơn trong 3 phút, hoàn vào ví | Đặt hàng/CRM | Khách |
| F10 | Theo dõi trạng thái đơn, xem lịch sử | Đặt hàng | Khách |
| F11 | Đặt lại đơn cũ | Đặt hàng | Khách |
| F12 | Xem điểm, hạng, ví, lịch sử giao dịch | CRM | Khách |
| F13 | Đổi điểm lấy voucher, xem voucher của tôi | CRM | Khách |
| F14 | Xem gợi ý "Dành cho bạn", "Thường mua cùng" | AI | Khách |
| F15 | Nhận đơn thời gian thực, cập nhật trạng thái | Xử lý đơn | Nhân viên |
| F16 | Báo hết món / bật tắt món, chỉnh giá theo chi nhánh | Xử lý đơn/Quản trị | Nhân viên, Quản lý |
| F17 | Quản lý chi nhánh, danh mục, sản phẩm, tùy chọn | Quản trị | Chủ chuỗi |
| F18 | Quản lý nhân viên và phân quyền theo chi nhánh | Quản trị | Chủ chuỗi, Quản lý |
| F19 | Quản lý voucher, chương trình khuyến mãi, hạng thành viên | CRM | Chủ chuỗi |
| F20 | Xem hồ sơ khách hàng | CRM | Quản lý, Chủ chuỗi |
| F21 | Chạy phân khúc RFM, xem nhóm khách | AI | Chủ chuỗi |
| F22 | Tạo chiến dịch voucher theo phân khúc | CRM/AI | Chủ chuỗi |
| F23 | Thống kê doanh thu, số đơn, món bán chạy | Thống kê | Quản lý, Chủ chuỗi |
| F24 | Thống kê hiệu quả voucher | Thống kê | Chủ chuỗi |

---

## 3. Kiến trúc hệ thống và yêu cầu phi chức năng

### 3.1. Kiến trúc

```mermaid
flowchart LR
    KH[Mini App khách hàng<br/>TypeScript, React]
    QT[Mini App quản trị<br/>TypeScript, React]
    BE[Backend nghiệp vụ<br/>Java Spring Boot<br/>REST API]
    AI[Dịch vụ AI<br/>Python FastAPI<br/>gợi ý món, RFM]
    PG[(PostgreSQL)]
    RD[(Redis)]
    ZL[Zalo<br/>đăng nhập, Checkout]

    KH --> BE
    QT --> BE
    BE --> PG
    BE --> RD
    BE <--> ZL
    BE <--> AI
    AI --> PG
    AI --> RD
```

| Thành phần | Vai trò |
|---|---|
| Mini App khách hàng, quản trị | Giao diện; gọi REST API của Backend |
| Backend (Java) | Toàn bộ nghiệp vụ; nơi duy nhất đọc/ghi dữ liệu nghiệp vụ |
| Dịch vụ AI (Python) | Huấn luyện mô hình gợi ý, tính RFM và phân cụm; không tự phát voucher, không tính giá, không tạo đơn |
| PostgreSQL | Dữ liệu chính |
| Redis | Cache thực đơn, phiên, giỏ hàng tạm, khóa chống xử lý trùng, thông báo đơn mới, kết quả gợi ý tính sẵn |

### 3.2. Yêu cầu phi chức năng
 
Các yêu cầu dưới đây được mô tả ở mức định hướng, phù hợp quy mô đồ án. Mức độ đáp ứng được quan sát và kiểm chứng ở mục 10 (so sánh trước/sau khi áp dụng giải pháp, không đặt ngưỡng số cứng).
 
#### a) Hiệu năng
 
| Mã | Yêu cầu | Mô tả mong muốn | Cách đáp ứng |
|---|---|---|---|
| NF01 | Phản hồi nhanh với các API đọc (thực đơn, chi nhánh, lịch sử đơn) | Khách thao tác mượt, không phải chờ lâu khi xem thực đơn | Cache thực đơn trên Redis, hủy cache khi chi nhánh đổi món/giá; phân trang danh sách |
| NF02 | Gợi ý hiển thị nhanh | Mục gợi ý hiện gần như tức thì | Gợi ý tính sẵn, đọc từ Redis; không chạy mô hình trong lúc khách gọi |
| NF03 | API ghi (tạo đơn, báo giá) xử lý ổn định | Đặt đơn không bị chậm rõ rệt | Truy vấn có chỉ mục; giỏ hàng tạm lưu Redis |
| NF04 | Đơn mới đến nhân viên gần như thời gian thực | Nhân viên thấy đơn mới ngay, không cần tải lại trang | Đẩy thời gian thực (SSE/WebSocket) kết hợp Redis pub/sub |
| NF05 | Truy vấn CSDL hiệu quả | Các truy vấn thường dùng có dùng chỉ mục | Chỉ mục trên đơn theo (chi nhánh, trạng thái, thời gian), đơn theo khách, giao dịch ví/điểm theo khách; kiểm tra bằng `EXPLAIN` |
| NF06 | Tác vụ nặng không làm chậm hệ thống | Huấn luyện gợi ý, tính RFM không ảnh hưởng người đang đặt hàng | Dịch vụ AI tách riêng, chạy theo lịch (ví dụ ban đêm), ghi kết quả về DB/Redis |
| NF07 | Giao diện Mini App tải nhanh | Màn hình chính hiển thị sớm | Tải dữ liệu theo màn hình, nén ảnh món, tránh tải thừa |
 
#### b) Bảo mật
 
| Mã | Yêu cầu | Cách đáp ứng |
|---|---|---|
| NF08 | Xác thực | Đăng nhập Zalo; Backend xác minh mã/token với Zalo rồi cấp phiên (JWT ngắn hạn hoặc phiên trên Redis); không tin mã người dùng do Mini App tự gửi lên |
| NF09 | Phân quyền theo vai trò và chi nhánh (RBAC) | Mỗi API kiểm tra vai trò; nhân viên/quản lý chỉ thao tác trong chi nhánh được gán; chỉ chủ chuỗi quản lý toàn chuỗi |
| NF10 | Chống truy cập dữ liệu của người khác | Khách chỉ xem/hủy đơn, ví, điểm, địa chỉ của chính mình (kiểm tra quyền sở hữu ở Backend, không chỉ dựa vào ID gửi lên) |
| NF11 | Toàn vẹn thanh toán | Xác thực chữ ký/mã xác thực của callback Zalo; đối soát số tiền với đơn; Backend tự tính giá, không tin giá từ Mini App; khóa chống xử lý trùng cho callback gọi lặp |
| NF12 | Toàn vẹn ví, điểm, voucher | Thao tác trong giao dịch CSDL (ACID); ví không âm; voucher không vượt số lượt dùng khi nhiều người dùng đồng thời (khóa/ràng buộc); mỗi biến động có bản ghi lịch sử |
| NF13 | Chống tấn công phổ biến | Kiểm tra và làm sạch dữ liệu đầu vào; truy vấn tham số hóa (chống SQL injection); thoát ký tự khi hiển thị (chống XSS); cấu hình CORS chặt |
| NF14 | Giới hạn lạm dụng | Giới hạn tần suất gọi API (rate limiting) cho các API nhạy cảm (đăng nhập, tạo đơn, dùng voucher) |
| NF15 | Bảo vệ kênh truyền và bí mật cấu hình | Dùng HTTPS; khóa API, bí mật Zalo, mật khẩu DB lưu ở biến môi trường, không đưa vào mã nguồn |
| NF16 | Bảo vệ dữ liệu cá nhân | Chỉ thu thập dữ liệu cần thiết (tên, số điện thoại, địa chỉ); che bớt số điện thoại trên màn hình quản trị; dữ liệu gửi cho dịch vụ AI chỉ dùng mã khách, không kèm tên/số điện thoại; đối chiếu quy định bảo vệ dữ liệu cá nhân hiện hành |
| NF17 | Truy vết (audit log) | Ghi nhật ký các thay đổi nhạy cảm: giá, voucher, phân quyền, giao dịch ví/điểm, chuyển trạng thái đơn (ai, khi nào, giá trị cũ/mới) |
 
#### c) Độ tin cậy, khả dụng
 
| Mã | Yêu cầu | Cách đáp ứng |
|---|---|---|
| NF18 | Chịu lỗi khi thành phần phụ gặp sự cố | Nếu Redis hoặc dịch vụ AI lỗi, hệ thống vẫn đặt hàng được; gợi ý quay về danh sách món bán chạy |
| NF19 | Tính nhất quán đơn hàng | Đơn quá hạn thanh toán được tự hủy bằng tác vụ định kỳ; chuyển trạng thái chỉ theo luồng hợp lệ |
| NF20 | Sao lưu và khôi phục | Sao lưu CSDL định kỳ; môi trường dựng lại được bằng Docker Compose |
 
#### d) Khả dụng sử dụng, bảo trì, tương thích
 
| Mã | Yêu cầu | Cách đáp ứng |
|---|---|---|
| NF21 | Dễ sử dụng | Giao diện tiếng Việt, ưu tiên thao tác trên điện thoại; luồng đặt đơn ngắn gọn (chi nhánh → món → giỏ → thanh toán) |
| NF22 | Tương thích | Chạy trong Zalo trên Android và iOS; màn hình quản trị dùng được trên máy tính bảng/điện thoại |
| NF23 | Dễ bảo trì | Tách lớp (controller, service, repository); tài liệu API bằng OpenAPI/Swagger; quản lý phiên bản mã nguồn bằng Git |
 
---

## 4. Phân tích thiết kế (hướng đối tượng)

Đồ án chọn **phân tích thiết kế hướng đối tượng (UML)**. Mỗi sản phẩm thiết kế phải kèm giải thích lý do và căn cứ.

### 4.1. Sản phẩm cần có

| Sản phẩm | Nội dung | Căn cứ/giải thích cần trình bày |
|---|---|---|
| Biểu đồ UC tổng quan | Các tác nhân (Khách, Nhân viên, Quản lý, Chủ chuỗi, Zalo, Dịch vụ AI) và nhóm UC theo phân hệ | Vì sao chọn các tác nhân này, vì sao gộp UC theo phân hệ (dựa vào mục 2) |
| Biểu đồ UC chức năng chính | Đặt hàng và thanh toán; Hủy đơn hoàn ví; Xử lý đơn; Quản lý voucher/chiến dịch; Phân khúc khách hàng | Quan hệ include/extend và lý do dùng |
| Đặc tả UC | Tiền điều kiện, luồng chính, luồng thay thế, hậu điều kiện | Bám quy định nghiệp vụ mục 1.4 |
| Biểu đồ hoạt động | Luồng đặt hàng, luồng hủy đơn (kiểm tra 3 phút), luồng cộng điểm và xét hạng | Các điểm rẽ nhánh nghiệp vụ |
| Biểu đồ tuần tự | Đặt hàng + thanh toán Checkout; hủy đơn hoàn ví; nhân viên cập nhật trạng thái và đẩy thông báo; tính RFM và phát voucher | Thứ tự tương tác giữa Mini App, Backend, Zalo, AI, DB |
| Biểu đồ lớp / mô hình dữ liệu | Các thực thể ở mục 2.2 | Dẫn sang thiết kế CSDL |
| Biểu đồ trạng thái đơn | Chờ thanh toán → Đã đặt → Đã xác nhận → Đang pha chế → Sẵn sàng → (Đang giao) → Hoàn tất; Đã hủy; Không thực hiện được | Điều kiện chuyển trạng thái |

### 4.2. Thiết kế cơ sở dữ liệu theo quy trình 4 bước

| Bước | Việc làm | Sản phẩm |
|---|---|---|
| 1. Xác định thực thể và thuộc tính | Từ mô tả bài toán, rút danh từ → thực thể, xác định thuộc tính và khóa | Danh sách thực thể, thuộc tính |
| 2. Xác định mối quan hệ và lực lượng | Xác định 1-1, 1-N, N-N giữa các thực thể | Mô hình ER |
| 3. Chuyển ER sang lược đồ quan hệ | Quy tắc ánh xạ: thực thể → bảng; N-N → bảng trung gian; khóa ngoại | Lược đồ quan hệ, khóa chính/ngoại |
| 4. Chuẩn hóa và hoàn thiện | Phân tích phụ thuộc hàm, đưa về tối thiểu 3NF, bổ sung ràng buộc, chỉ mục | Lược đồ chuẩn hóa, giải thích từng bước chuẩn hóa |



---

## 5. Thiết kế giao diện: sơ đồ phân trang

Thiết kế dự kiến 16 trang, có sơ đồ user flow; cài đặt bằng mã Front-end.

### 5.1. Mini App khách hàng

| # | Trang | Chức năng liên quan |
|---|---|---|
| P01 | Trang chủ (đăng nhập Zalo, chi nhánh gần nhất, "Dành cho bạn") | F01, F03, F14 |
| P02 | Chọn chi nhánh (theo khoảng cách) | F03 |
| P03 | Thực đơn | F04 |
| P04 | Chi tiết món và tùy chọn | F05 |
| P05 | Giỏ hàng ("Thường mua cùng", voucher) | F06, F07, F14 |
| P06 | Xác nhận đơn và thanh toán | F07, F08 |
| P07 | Theo dõi đơn (có nút hủy trong 3 phút) | F09, F10 |
| P08 | Lịch sử đơn (đặt lại) | F10, F11 |
| P09 | Tài khoản: điểm, hạng, ví, lịch sử giao dịch | F12 |
| P10 | Voucher của tôi và đổi điểm | F13 |

### 5.2. Mini App quản trị

| # | Trang | Chức năng liên quan |
|---|---|---|
| P11 | Đơn hàng thời gian thực (nhân viên) | F15, F16 |
| P12 | Quản lý thực đơn và giá theo chi nhánh | F16, F17 |
| P13 | Quản lý voucher và chiến dịch | F19, F22 |
| P14 | Phân khúc khách hàng | F20, F21 |
| P15 | Quản lý nhân viên, phân quyền | F18 |
| P16 | Thống kê (doanh thu, đơn, món bán chạy, hiệu quả voucher) | F23, F24 |

### 5.3. User flow chính (khách hàng)

```mermaid
flowchart LR
    A[Trang chủ P01] --> B[Chọn chi nhánh P02]
    B --> C[Thực đơn P03]
    C --> D[Chi tiết món P04]
    D --> E[Giỏ hàng P05]
    E --> F[Xác nhận, thanh toán P06]
    F --> G[Theo dõi đơn P07]
    G -->|Hủy trong 3 phút| H[Hoàn vào ví P09]
    G -->|Hoàn tất| I[Cộng điểm, xét hạng P09]
    I --> J[Lịch sử, đặt lại P08]
    J --> E
```

---

## 6. Thiết kế API Backend

Mục tiêu: Dự kiến 30 end-point. Tất cả đều có kiểm thử Postman.

### 6.1. End-point CRUD 

| # | Method | Đường dẫn | Mô tả | Vai trò |
|---|---|---|---|---|
| C01 | GET | `/api/branches` | Danh sách chi nhánh | Tất cả |
| C02 | POST | `/api/branches` | Tạo chi nhánh | Chủ chuỗi |
| C03 | PUT | `/api/branches/{id}` | Sửa chi nhánh | Chủ chuỗi |
| C04 | DELETE | `/api/branches/{id}` | Xóa/ngừng chi nhánh | Chủ chuỗi |
| C05 | GET | `/api/products` | Danh sách sản phẩm | Tất cả |
| C06 | POST | `/api/products` | Tạo sản phẩm (kèm tùy chọn) | Chủ chuỗi |
| C07 | PUT | `/api/products/{id}` | Sửa sản phẩm | Chủ chuỗi |
| C08 | DELETE | `/api/products/{id}` | Xóa/ngừng sản phẩm | Chủ chuỗi |
| C09 | GET | `/api/vouchers` | Danh sách voucher | Quản trị |
| C10 | POST | `/api/vouchers` | Tạo voucher | Chủ chuỗi |
| C11 | PUT | `/api/vouchers/{id}` | Sửa voucher | Chủ chuỗi |
| C12 | DELETE | `/api/vouchers/{id}` | Xóa/ngừng voucher | Chủ chuỗi |
| C13 | GET | `/api/me/addresses` | Danh sách địa chỉ của tôi | Khách |
| C14 | POST | `/api/me/addresses` | Thêm địa chỉ | Khách |
| C15 | PUT | `/api/me/addresses/{id}` | Sửa địa chỉ | Khách |
| C16 | DELETE | `/api/me/addresses/{id}` | Xóa địa chỉ | Khách |
| C17 | GET | `/api/staff` | Danh sách nhân viên (theo chi nhánh) | Quản lý |
| C18 | POST | `/api/staff` | Thêm nhân viên, gán vai trò, chi nhánh | Quản lý, Chủ chuỗi |
| C19 | PUT | `/api/staff/{id}` | Sửa vai trò/chi nhánh | Quản lý, Chủ chuỗi |
| C20 | DELETE | `/api/staff/{id}` | Vô hiệu hóa nhân viên | Quản lý, Chủ chuỗi |

### 6.2. End-point nghiệp vụ

| # | Method | Đường dẫn | Mô tả nghiệp vụ | Vai trò |
|---|---|---|---|---|
| B01 | POST | `/api/auth/zalo-login` | Đổi mã Zalo lấy phiên, tạo khách nếu chưa có | Khách |
| B02 | GET | `/api/branches/nearby?lat=&lng=` | Chi nhánh gần nhất, sắp theo khoảng cách | Khách |
| B03 | GET | `/api/branches/{id}/menu` | Thực đơn của chi nhánh: giá riêng, món đang bán/hết | Khách |
| B04 | PUT | `/api/branches/{id}/products/{pid}` | Bật/tắt món, báo hết món, chỉnh giá tại chi nhánh | Nhân viên, Quản lý |
| B05 | POST | `/api/orders/quote` | Tính tiền hàng, voucher, phí giao, dùng ví | Khách |
| B06 | POST | `/api/orders` | Tạo đơn trạng thái "Chờ thanh toán" | Khách |
| B07 | POST | `/api/payments/zalo/callback` | Xác nhận thanh toán, chuyển đơn cho chi nhánh, chống xử lý trùng | Zalo |
| B08 | POST | `/api/orders/{id}/cancel` | Hủy trong 3 phút, hoàn ví, trả voucher/điểm | Khách |
| B09 | PUT | `/api/orders/{id}/status` | Chuyển trạng thái đơn theo luồng hợp lệ | Nhân viên |
| B10 | GET | `/api/branches/{id}/orders/stream` | Nhận đơn mới thời gian thực (SSE/WebSocket) | Nhân viên |
| B11 | POST | `/api/orders/{id}/reorder` | Đặt lại đơn cũ (kiểm tra món còn bán) | Khách |
| B12 | GET | `/api/me/loyalty` | Điểm, hạng, ví, lịch sử giao dịch điểm và ví | Khách |
| B13 | POST | `/api/rewards/redeem` | Đổi điểm lấy voucher | Khách |
| B14 | GET | `/api/recommendations/for-you` | Gợi ý "Dành cho bạn" (đã lọc món hết) | Khách |
| B15 | GET | `/api/recommendations/together?productIds=` | Gợi ý "Thường mua cùng" | Khách |
| B16 | POST | `/api/admin/segments/run` | Chạy RFM và phân cụm, lưu nhóm từng khách | Chủ chuỗi |
| B17 | GET | `/api/admin/segments` | Xem nhóm khách và đặc trưng từng nhóm | Chủ chuỗi |
| B18 | POST | `/api/admin/campaigns` | Tạo chiến dịch, phát voucher cho một phân khúc | Chủ chuỗi |
| B19 | GET | `/api/admin/stats/revenue` | Doanh thu, số đơn theo chi nhánh và thời gian | Quản lý, Chủ chuỗi |
| B20 | GET | `/api/admin/stats/top-products` | Món bán chạy | Quản lý, Chủ chuỗi |
| B21 | GET | `/api/admin/stats/voucher-effectiveness` | Lượt phát/dùng, tỷ lệ dùng, doanh thu tạo ra | Chủ chuỗi |

Tổng: 20 end-point CRUD và 21 end-point nghiệp vụ.

### 6.3. Dịch vụ AI (nội bộ giữa Backend và Python)
- `POST /ai/train/recommendation`: huấn luyện lại mô hình gợi ý (chạy hằng đêm).
- `POST /ai/segments/compute`: tính RFM, phân cụm, trả về nhóm từng khách.
- Kết quả gợi ý lưu vào Redis; Backend lọc món hết hàng trước khi trả cho Mini App.

---

## 7. Chức năng AI

### 7.1. Gợi ý món
- **Đầu vào:** lịch sử đơn (khách, món, chi nhánh, giờ).
- **"Dành cho bạn":** collaborative filtering (dựa trên hành vi khách tương tự).
- **"Thường mua cùng":** độ đồng xuất hiện/luật kết hợp giữa các món trong cùng đơn.
- **Khách mới (cold-start):** món bán chạy theo chi nhánh và khung giờ.
- **Lọc:** bỏ món hết/ngừng bán tại chi nhánh trước khi hiển thị.
- **Huấn luyện:** định kỳ (ví dụ mỗi đêm); kết quả lưu Redis.
- **Đánh giá:** so sánh với **baseline món bán chạy** bằng hit rate, precision@k, recall@k trên tập kiểm tra tách theo thời gian.

### 7.2. Phân khúc khách hàng (RFM + phân cụm)
1. Tính **Recency** (số ngày từ lần mua gần nhất), **Frequency** (số đơn), **Monetary** (tổng tiền hàng) từ các đơn đã hoàn tất.
2. Chuẩn hóa, phân cụm bằng K-Means (chọn số cụm bằng elbow và silhouette), đối chiếu với chấm điểm RFM theo phân vị.
3. Gán nhãn nhóm theo đặc trưng trung bình của cụm:

| Nhóm | Đặc điểm | Voucher gợi ý |
|---|---|---|
| Khách giá trị cao | Mua gần đây, thường xuyên, chi nhiều | Ưu đãi riêng, tri ân |
| Khách trung thành | Mua đều, chi vừa | Voucher tích lũy |
| Khách mới | Ít đơn, mới mua | Voucher chào mừng, khuyến khích đơn thứ hai |
| Khách sắp rời bỏ | Từng mua nhiều nhưng lâu chưa quay lại | Voucher "quay lại" có thời hạn |
| Khách đã rời bỏ | Rất lâu không mua | Voucher mạnh một lần hoặc không tác động |

4. Lưu nhóm của từng khách; chủ chuỗi tạo chiến dịch voucher theo nhóm, Backend phát voucher và ghi nhận lượt dùng.
- **Đánh giá:** silhouette, Davies-Bouldin, độ ổn định giữa các lần chạy, tính diễn giải; hiệu quả voucher (tỷ lệ dùng, tỷ lệ quay lại, doanh thu tăng thêm) so với phát đại trà/nhóm đối chứng.

---

## 8. Luồng đơn hàng

1. Khách chọn chi nhánh (theo khoảng cách), chọn món (tự chọn hoặc theo gợi ý), cho vào giỏ.
2. Chọn hình thức nhận, nhập voucher, chọn dùng ví. Backend tính tổng tiền, phí giao (B05).
3. Backend tạo đơn **Chờ thanh toán** (B06).
4. Khách thanh toán qua Zalo Checkout; thanh toán thành công thì đơn chuyển cho chi nhánh (B07). Quá hạn chưa thanh toán thì đơn tự hủy.
5. Trong 3 phút sau thanh toán, khách có thể hủy; tiền hoàn vào ví (B08).
6. Nhân viên xử lý: xác nhận → pha chế → sẵn sàng → giao hoặc nhận tại cửa hàng → hoàn tất (B09); hết món thì báo hết món (B04).
7. Đơn hoàn tất: cộng điểm, xét lại hạng.
8. Dữ liệu đơn mới được dùng để huấn luyện lại gợi ý và cập nhật phân khúc.

**Trạng thái:** Chờ thanh toán → Đã đặt → Đã xác nhận → Đang pha chế → Sẵn sàng → (Đang giao) → Hoàn tất. Ngoài ra: **Đã hủy** (chưa thanh toán, hoặc hủy trong 3 phút), **Không thực hiện được** (đã thanh toán, chi nhánh không làm được; hoàn ví).

---

## 9. Công nghệ

| Phần | Công nghệ |
|---|---|
| Mini App khách hàng và quản trị | TypeScript, React, Zalo Mini App SDK |
| Backend | Java, Spring Boot, REST API |
| Dịch vụ AI | Python, FastAPI, pandas, scikit-learn; implicit/LightFM hoặc tự cài đặt |
| Cơ sở dữ liệu | PostgreSQL |
| Cache, thông báo thời gian thực | Redis |
| Thanh toán, đăng nhập | Zalo Checkout SDK, Zalo Open API |
| Kiểm thử API | Postman (collection + kịch bản + minh chứng) |
| Triển khai | Docker, Docker Compose, Zalo miniapp |

---

## 10. Kiểm thử
 
- Kiểm thử **tất cả end-point** (mục 6) bằng Postman: mỗi end-point có ít nhất một ca thành công và một ca lỗi (thiếu quyền, dữ liệu sai, trạng thái không hợp lệ).
- Kiểm thử **phi chức năng** (mục 3.2):
  - Hiệu năng (NF01–NF04): dùng Postman (hiển thị thời gian phản hồi của từng request) hoặc Postman Runner/công cụ tương đương gọi lặp nhiều lần, ghi nhận thời gian phản hồi trung bình; so sánh trước/sau khi dùng cache Redis; dùng `EXPLAIN` kiểm tra chỉ mục (NF05). Kết quả được trình bày dưới dạng bảng so sánh, không đặt ngưỡng số cứng.
  - Bảo mật (NF08–NF14, NF17): thử gọi API không có token, token hết hạn, sai vai trò, khác chi nhánh; thử xem đơn của khách khác; gọi callback thanh toán sai chữ ký và gọi lặp; gửi dữ liệu có ký tự độc hại; gửi nhiều yêu cầu dùng cùng một voucher đồng thời để kiểm tra không vượt lượt dùng; kiểm tra nhật ký ghi đúng.
  - Chịu lỗi (NF18): tắt Redis/dịch vụ AI, kiểm tra vẫn đặt được đơn và gợi ý quay về món bán chạy.
- Xuất collection Postman và chụp ảnh kết quả làm minh chứng đưa vào báo cáo/phụ lục.
- Ca nghiệp vụ trọng tâm cần kiểm: hủy đúng 3 phút/quá 3 phút; thanh toán callback gọi lặp (chống trùng); dùng voucher hết lượt/không đủ điều kiện; hoàn ví và trả điểm; chuyển trạng thái sai thứ tự; khách xem đơn của người khác; nhân viên thao tác ngoài chi nhánh của mình.

---

## 11. Phạm vi, giả định và đối chiếu yêu cầu cẩm nang

### 11.1. Phạm vi
**Triển khai trong đồ án (Full-stack):** hai Mini App (dự kiến 16 trang), Backend REST API (mục 6), CSDL PostgreSQL, hai module AI (mục 7), phân tích thiết kế (mục 4), kiểm thử Postman (mục 10).

**Ngoài phạm vi:** hoàn tiền về nguồn thanh toán gốc, tiền mặt, ứng dụng riêng cho shipper, quản lý kho nguyên liệu, chấm công/lương, tích hợp POS, chatbot.

**Giả định:**
- Giao hàng do nhân viên chi nhánh thực hiện; phí giao tính theo khoảng cách.
- Cửa sổ hủy 3 phút tính từ lúc thanh toán thành công, chỉ áp dụng khi đơn chưa "Đang pha chế".
- Chưa có đơn hàng thật nên dữ liệu huấn luyện dùng dữ liệu mô phỏng hoặc dữ liệu công khai về quán cà phê.
- API Zalo (đăng nhập, Checkout) đối chiếu tài liệu hiện hành khi xây dựng; nếu môi trường kiểm thử bị giới hạn thì dùng mô phỏng thanh toán và nêu rõ trong báo cáo.


### 11.2. Kế hoạch 10 tuần

| Tuần | Công việc | Mốc |
|---|---|---|
| 1 | Hoàn thiện mô tả bài toán, đề cương, chức năng; UC tổng quan | Nộp đề cương cho GVHD |
| 2 | UC chi tiết, hoạt động, tuần tự; thiết kế CSDL 4 bước | |
| 3 | Dựng CSDL, Backend CRUD (C01–C20), Postman | |
| 4 | Backend nghiệp vụ: menu, báo hết món, báo giá, tạo đơn, thanh toán, hủy | |
| 5 | Mini App khách: P01–P07; báo cáo tiến độ | **Cuối tuần 5: nộp báo cáo tiến độ + slide** |
| 6 | Mini App quản trị: P11–P16; đơn thời gian thực | **Tuần 6: báo cáo tiến độ trước hội đồng** |
| 7 | CRM: điểm, hạng, ví, voucher; P08–P10; dịch vụ AI gợi ý | |
| 8 | AI: RFM, phân cụm, chiến dịch voucher, đánh giá so baseline; hoàn tất học phí | |
| 9 | Hoàn thiện kiểm thử, minh chứng; viết báo cáo; nộp đơn xin bảo vệ | |
| 10 | Hoàn thành báo cáo và slide theo mẫu; GVHD kiểm tra trực tiếp | **Cuối tuần 10: nộp báo cáo, slide** |

---


## 12. Kết quả mong đợi
- Mini App khách hàng: chọn chi nhánh, đặt, thanh toán, hủy trong 3 phút, theo dõi đơn, tích điểm, ví, voucher, xem gợi ý.
- Mini App quản trị: chi nhánh nhận và xử lý đơn thời gian thực, báo hết món; chủ chuỗi quản lý và xem thống kê.
- CRM hoạt động đầy đủ với lịch sử giao dịch điểm và ví.
- Gợi ý món có số liệu so với baseline món bán chạy; phân khúc RFM + phân cụm được dùng để phát voucher nhắm đối tượng, có số liệu đánh giá.
- Bộ tài liệu phân tích thiết kế, CSDL 4 bước, collection Postman và minh chứng kiểm thử.