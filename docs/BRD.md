# Mô tả bài toán: Hệ thống quản lý chuỗi cửa hàng cà phê tích hợp đặt hàng trực tuyến trên Zalo Mini App




## 1. Bài toán

### 1.1. Bối cảnh
Chuỗi cà phê nhiều chi nhánh thường gặp các khó khăn sau:
- Đơn hàng, khách hàng, thực đơn, giá và khuyến mãi bị phân tán theo từng cửa hàng, khó quản lý thống nhất.
- Chủ chuỗi khó theo dõi doanh thu và hiệu quả từng chi nhánh.
- Khách muốn đặt trước để khỏi xếp hàng, nhưng ít người muốn cài thêm ứng dụng riêng.
- Khách quen chưa được chăm sóc đúng mức (chưa có tích điểm, ưu đãi theo hạng) và chưa được gợi ý món phù hợp.

Zalo có lượng người dùng lớn tại Việt Nam nên Zalo Mini App là kênh phù hợp: khách dùng ngay trong Zalo, không cần cài đặt.

### 1.2. Mục tiêu
Xây dựng hệ thống cho phép:
1. Khách hàng đặt đồ uống và thanh toán trực tuyến ngay trong Zalo.
2. Chi nhánh nhận và xử lý đơn theo thời gian thực.
3. Chủ chuỗi quản lý tập trung thực đơn, giá, khuyến mãi, nhân sự, khách hàng và xem thống kê toàn chuỗi.
4. Khách hàng được tích điểm, lên hạng thành viên và nhận ưu đãi.
5. Khách hàng được hỗ trợ bởi AI: **chatbot tiếng Việt** (đặt hàng tự động và hỗ trợ khi khách gặp vấn đề, dùng mô hình NLP do nhóm tự huấn luyện) và **gợi ý món** phù hợp.

### 1.3. Đối tượng sử dụng

| Đối tượng | Dùng để làm gì |
|---|---|
| Khách hàng | Xem thực đơn, đặt hàng, thanh toán, theo dõi đơn, tích điểm, nhận gợi ý, trò chuyện với chatbot |
| Nhân viên chi nhánh | Nhận đơn, pha chế, cập nhật trạng thái, giao hàng |
| Quản lý chi nhánh | Quản lý nhân viên, món bán tại chi nhánh, xem thống kê chi nhánh |
| Chủ chuỗi | Quản lý toàn bộ chuỗi: chi nhánh, thực đơn, khuyến mãi, hạng thành viên, thống kê |

### 1.4. Quy định nghiệp vụ chính
- Hai hình thức nhận hàng: **nhận tại quán** và **giao tận nơi**.
- **Thanh toán trước** cho mọi đơn, qua **Zalo Checkout SDK**. Không có tiền mặt/COD.
- **Không hoàn tiền**. Khách chỉ hủy được đơn chưa thanh toán.
- Thực đơn dùng chung toàn chuỗi; mỗi chi nhánh có thể bật/tắt món và điều chỉnh giá.
- Một đơn thuộc một chi nhánh; mã giảm giá chỉ áp lên tiền hàng, không áp lên phí giao.

---

## 2. Hệ thống gồm những gì

Hệ thống có hai ứng dụng cho người dùng, một backend trung tâm và một dịch vụ AI.

```mermaid
flowchart LR
    KH[Mini App khách hàng<br/>TypeScript]
    QT[Mini App quản trị<br/>TypeScript]
    BE[Backend nghiệp vụ<br/>Java Spring Boot]
    AI[Dịch vụ AI<br/>Python FastAPI<br/>mô hình NLP tự huấn luyện]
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
| Mini App khách hàng | Giao diện đặt hàng, thanh toán, theo dõi đơn, tích điểm, xem gợi ý, màn hình chat với chatbot |
| Mini App quản trị | Giao diện cho nhân viên, quản lý, chủ chuỗi; nhận đơn mới theo thời gian thực |
| Backend (Java) | Toàn bộ nghiệp vụ: người dùng, chi nhánh, thực đơn, giỏ hàng, đơn hàng, thanh toán, khuyến mãi, tích điểm, thống kê. Là nơi duy nhất đọc/ghi dữ liệu nghiệp vụ |
| Dịch vụ AI (Python) | Chatbot đặt hàng, chatbot hỗ trợ khách và gợi ý món. Không tự quyết định giá hay tạo đơn; mọi thao tác đi qua Backend |
| PostgreSQL | Lưu dữ liệu chính (người dùng, đơn hàng, thực đơn, điểm...) |
| Redis | Cache thực đơn, phiên đăng nhập, giỏ hàng tạm, khóa chống xử lý trùng, phát thông báo đơn mới, lưu kết quả gợi ý đã tính sẵn |

Dữ liệu được đồng bộ giữa các chi nhánh nhờ cùng dùng một Backend và một cơ sở dữ liệu tập trung.

---

## 3. Các chức năng chính

### 3.1. Khách hàng
- Đăng nhập bằng Zalo, cập nhật hồ sơ, quản lý địa chỉ giao.
- Xem danh sách chi nhánh, chọn chi nhánh, xem thực đơn, tùy chỉnh đồ uống (size, đường, đá, topping).
- Giỏ hàng, nhập mã khuyến mãi, chọn nhận tại quán hoặc giao tận nơi.
- Thanh toán bằng Checkout SDK, theo dõi trạng thái đơn, xem lịch sử, đặt lại đơn cũ.
- Xem điểm, hạng thành viên và ưu đãi.
- Nhận gợi ý món; trò chuyện với chatbot để đặt hàng và để được hỗ trợ khi gặp vấn đề; gửi yêu cầu hỗ trợ đến nhân viên khi chatbot chưa giải quyết được.

### 3.2. Quản trị
- Quản lý chi nhánh, danh mục, sản phẩm, tùy chọn, giá và trạng thái bán theo chi nhánh.
- Nhận đơn thời gian thực và xử lý: xác nhận, pha chế, sẵn sàng, giao, hoàn tất.
- Quản lý khách hàng, khuyến mãi, chương trình tích điểm và hạng thành viên.
- Quản lý nhân viên và phân quyền theo vai trò và chi nhánh.
- Thống kê doanh thu, số đơn, sản phẩm bán chạy theo chi nhánh.
- Tiếp nhận và xử lý yêu cầu hỗ trợ do chatbot chuyển sang (xem hội thoại và đơn liên quan, trả lời khách, đóng yêu cầu).

### 3.3. Tích điểm và hạng thành viên
- Khách được cộng điểm theo giá trị tiền hàng của đơn khi đơn hoàn tất (không tính phí giao).
- Hạng thành viên (ví dụ Thành viên, Bạc, Vàng) xác định theo tổng chi tiêu trong một khoảng thời gian.
- Mỗi hạng có quyền lợi riêng: hệ số cộng điểm cao hơn, ưu đãi hoặc voucher riêng.
- Điểm có thể dùng để đổi ưu đãi.
- Do không hoàn tiền và đơn đã thanh toán không hủy được, hệ thống gần như không phải thu hồi điểm.

---

## 4. Chức năng AI

### 4.1. Gợi ý món

**Bài toán:** khách thường phân vân khi chọn món. Hệ thống gợi ý món phù hợp để tăng tiện lợi và giá trị đơn.

**Gợi ý ở đâu**
- Trang chủ: mục "Dành cho bạn".
- Giỏ hàng: mục "Thường mua cùng" (ví dụ thêm bánh cho món cà phê).
- Trong chatbot khi khách hỏi "nên uống gì".

**Cách hoạt động bên trong**
1. Dữ liệu đầu vào: lịch sử đơn hàng (khách nào mua món nào, ở chi nhánh nào, giờ nào).
2. Mô hình chính: gợi ý dựa trên hành vi của những khách giống nhau (collaborative filtering) kết hợp món hay được mua cùng nhau.
3. Khách mới chưa có lịch sử: gợi ý món bán chạy theo chi nhánh và khung giờ.
4. Món hết hàng hoặc ngừng bán tại chi nhánh được lọc bỏ trước khi hiển thị.
5. Mô hình được huấn luyện định kỳ (ví dụ mỗi đêm); kết quả gợi ý được lưu vào Redis để trả về nhanh.

**Đánh giá:** so sánh với cách đơn giản (chỉ gợi ý món bán chạy) bằng các chỉ số như hit rate, precision@k trên dữ liệu đơn hàng đã tách riêng để kiểm tra.

### 4.2. Chatbot tiếng Việt: đặt hàng và hỗ trợ khách

**Hướng tiếp cận tự huấn luyện**
Không huấn luyện mô hình ngôn ngữ lớn từ đầu vì cần lượng dữ liệu và tài nguyên tính toán rất lớn, không khả thi với đồ án. Thay vào đó, đồ án **tinh chỉnh (fine-tune) mô hình tiền huấn luyện cho tiếng Việt** (ví dụ PhoBERT) trên dữ liệu hội thoại của quán. Đây là phần "tự huấn luyện" của đồ án: chạy được trên GPU phổ thông, không phụ thuộc dịch vụ bên ngoài, và kiểm soát được nội dung trả lời.

**Chatbot có hai chế độ**, dùng chung một bộ xử lý ngôn ngữ:
- **Đặt hàng:** khách nhắn "cho mình 2 cà phê sữa đá ít đường và 1 trà đào, giao về nhà", chatbot dựng giỏ hàng.
- **Hỗ trợ:** khách hỏi hoặc phản ánh vấn đề, chatbot trả lời hoặc chuyển nhân viên (xem 4.3).

**Cách hoạt động bên trong**
1. **Tiền xử lý:** chuẩn hóa tin nhắn (chữ thường, sửa viết tắt như "ko", "cf", xử lý gõ không dấu, sai chính tả) và tách từ tiếng Việt.
2. **Phân loại ý định (intent):** đặt món, sửa giỏ hàng, xác nhận/từ chối, hỏi thực đơn và giá, hỏi trạng thái đơn, phản ánh sự cố, hỏi chính sách, hỏi điểm/hạng, chào hỏi, ngoài phạm vi...
3. **Trích xuất thông tin (slot):** tên món, số lượng, size, mức đường, mức đá, topping, hình thức nhận, địa chỉ. Tên món được khớp gần đúng với thực đơn thật của chi nhánh.
4. **Quản lý hội thoại:** lưu ngữ cảnh (đang đặt dở gì, còn thiếu thông tin gì) và quyết định bước tiếp theo: hỏi lại, gọi Backend, hay trả lời.
5. **Tạo câu trả lời:** dùng mẫu câu điền dữ liệu thật lấy từ Backend (giá, phí giao, trạng thái đơn), nên chatbot không bịa số liệu. Nếu còn thời gian, có thể mở rộng bằng cách tinh chỉnh một mô hình sinh văn bản nhỏ mã nguồn mở để câu trả lời tự nhiên hơn.

```mermaid
sequenceDiagram
    participant K as Khách
    participant M as Mini App
    participant B as Backend
    participant A as Dịch vụ AI

    K->>M: "Cho mình 2 cà phê sữa đá ít đường, giao về nhà"
    M->>B: Gửi tin nhắn
    B->>A: Tin nhắn + ngữ cảnh (chi nhánh, giỏ hàng)
    A->>A: Chuẩn hóa, phân loại ý định, trích thông tin
    A->>B: Thêm món vào giỏ (nếu đủ thông tin)
    B-->>A: Giỏ hàng, giá, phí giao (do Backend tính)
    A-->>M: Câu trả lời + tóm tắt đơn để xác nhận
    K->>M: "Đồng ý"
    M->>B: Tạo đơn
    B-->>M: Đơn chờ thanh toán
    M->>K: Mở thanh toán Checkout
```

**Quy tắc kiểm soát**
- Chỉ đặt được món có trong thực đơn của chi nhánh và đang bán.
- Hỏi lại khi thiếu thông tin hoặc có nhiều cách hiểu (ví dụ không nói rõ size).
- Luôn đọc lại đơn và chờ khách xác nhận trước khi tạo đơn. Chatbot không tự thanh toán.
- Giá và phí giao luôn do Backend tính.
- Nếu độ tin cậy thấp hoặc hỏi lại nhiều lần mà vẫn không hiểu, hướng dẫn khách đặt bằng giao diện thông thường hoặc chuyển nhân viên.
- Giới hạn tần suất và độ dài tin nhắn để tránh lạm dụng.

**Dữ liệu huấn luyện** (do nhóm tự xây dựng)
- Sinh tự động từ thực đơn theo các mẫu câu, kèm biến thể: viết tắt, sai chính tả, không dấu, đổi thứ tự.
- Viết tay các mẫu hội thoại đặt hàng và hỗ trợ (ước lượng vài nghìn câu có gán nhãn ý định và thông tin).
- Thu thêm câu hỏi thật khi cho bạn bè, người dùng thử sử dụng, rồi gán nhãn và huấn luyện lại.

**Đánh giá:** độ chính xác và F1 của phân loại ý định, F1 của trích xuất thông tin, tỷ lệ dựng đúng giỏ hàng, số lượt hỏi lại trung bình, tỷ lệ đặt hàng hoàn tất qua chatbot.

### 4.3. Hỗ trợ khách hàng tự động

**Bài toán:** khi khách gặp vấn đề (đơn lâu, sai hoặc thiếu món, thanh toán xong nhưng chưa thấy đơn, mã giảm giá không dùng được, điểm không đúng, thắc mắc chính sách), khách được trả lời ngay và nhân viên không phải trả lời đi trả lời lại cùng một câu hỏi.

| Loại vấn đề | Cách xử lý |
|---|---|
| Câu hỏi chung: chính sách giao hàng, giờ mở cửa, cách dùng voucher, cách tích điểm, quy định không hoàn tiền | Tìm câu trả lời trong kho câu hỏi thường gặp và chính sách bằng tìm kiếm theo ngữ nghĩa (biểu diễn câu bằng mô hình tiếng Việt), trả lời bằng nội dung có sẵn |
| Hỏi về đơn của chính khách ("đơn của mình đâu rồi?") | Chatbot lấy trạng thái đơn của đúng khách đó từ Backend (xác thực qua đăng nhập Zalo) và giải thích: đơn đang ở bước nào, vì sao chưa thấy đơn (ví dụ chưa thanh toán xong) |
| Sự cố cần người xử lý: sai hoặc thiếu món, giao quá chậm, đã trả tiền nhưng đơn lỗi | Chatbot ghi nhận thông tin, tạo yêu cầu hỗ trợ gắn với đơn, chuyển cho nhân viên chi nhánh hoặc quản lý và báo khách đã ghi nhận |

**Quy tắc**
- Hệ thống không hoàn tiền, nên chatbot **không hứa hoàn tiền**. Chatbot chỉ giải thích chính sách và chuyển nhân viên khi cần xử lý.
- Chuyển nhân viên khi độ tin cậy thấp, khách tỏ ra bức xúc, hoặc khách yêu cầu gặp người.
- Chỉ truy cập dữ liệu đơn của chính khách đang trò chuyện.

**Đánh giá:** độ chính xác tìm đúng câu trả lời trong kho câu hỏi thường gặp, tỷ lệ vấn đề được chatbot tự giải quyết, tỷ lệ chuyển nhân viên đúng lúc.

---

## 5. Luồng hoạt động chính của một đơn hàng

1. Khách chọn chi nhánh, chọn món (tự chọn, theo gợi ý hoặc qua chatbot) và cho vào giỏ.
2. Chọn hình thức nhận (tại quán hoặc giao), nhập mã giảm giá nếu có. Backend tính tổng tiền, phí giao.
3. Backend tạo đơn ở trạng thái **chờ thanh toán**.
4. Khách thanh toán qua Zalo Checkout. Thanh toán thành công thì đơn chuyển cho chi nhánh. Quá thời hạn mà chưa thanh toán thì đơn tự hủy.
5. Nhân viên chi nhánh nhận đơn trên Mini App quản trị: xác nhận → pha chế → sẵn sàng → giao hoặc khách nhận tại quán → hoàn tất.
6. Khách theo dõi trạng thái trong Mini App.
7. Khi đơn hoàn tất, khách được cộng điểm và hệ thống xét lại hạng thành viên.
8. Dữ liệu đơn hàng mới đi vào kho dữ liệu dùng để huấn luyện lại mô hình gợi ý.

Trạng thái đơn: Chờ thanh toán → Đã đặt → Đã xác nhận → Đang pha chế → Sẵn sàng → (Đang giao) → Hoàn tất. Ngoài ra có trạng thái Đã hủy (chưa thanh toán) và Không thực hiện được (đã thanh toán nhưng chi nhánh không làm được, xử lý thủ công vì không hoàn tiền).

---

## 6. Công nghệ

| Phần | Công nghệ |
|---|---|
| Mini App khách hàng và quản trị | TypeScript, React, Zalo Mini App SDK |
| Backend nghiệp vụ | Java, Spring Boot |
| Dịch vụ AI | Python, FastAPI, PyTorch, Hugging Face Transformers; mô hình tiền huấn luyện tiếng Việt (ví dụ PhoBERT) được tinh chỉnh; công cụ tách từ tiếng Việt; thư viện gợi ý (ví dụ implicit/LightFM hoặc tự cài đặt) |
| Cơ sở dữ liệu | PostgreSQL |
| Cache và thông báo thời gian thực | Redis |
| Thanh toán, đăng nhập | Zalo Checkout SDK, Zalo Open API |
| Triển khai | Docker, Docker Compose |

---

## 7. Phạm vi và giả định

**Trong phạm vi:** hai Mini App, Backend, dịch vụ AI (gợi ý món, chatbot đặt hàng và hỗ trợ khách), đặt hàng nhận tại quán và giao tận nơi, thanh toán trước bằng Checkout SDK, khuyến mãi, tích điểm/hạng thành viên, thống kê theo chi nhánh.

**Ngoài phạm vi:** hoàn tiền, thanh toán tiền mặt, ứng dụng riêng cho shipper, quản lý kho nguyên liệu, chấm công/lương, tích hợp máy POS.

**Giả định:**
- Việc giao hàng do nhân viên chi nhánh thực hiện, phí giao tính theo khoảng cách.
- Đồ án chưa có đơn hàng thật nên dữ liệu huấn luyện gợi ý dùng dữ liệu mô phỏng hoặc dữ liệu công khai về bán hàng quán cà phê.
- Chatbot dùng mô hình được **tinh chỉnh** từ mô hình tiền huấn luyện tiếng Việt, không huấn luyện từ đầu (xem 4.2). Dữ liệu hội thoại huấn luyện do nhóm tự xây dựng.
- API cụ thể của Zalo (đăng nhập, Checkout) cần đối chiếu tài liệu hiện hành khi xây dựng.

---

## 8. Kết quả mong đợi

- Mini App khách hàng cho phép đặt và thanh toán đồ uống hoàn chỉnh trong Zalo.
- Mini App quản trị cho phép chi nhánh xử lý đơn theo thời gian thực và chủ chuỗi quản lý, xem thống kê toàn chuỗi.
- Chương trình tích điểm và hạng thành viên hoạt động.
- Gợi ý món, chatbot đặt hàng và chatbot hỗ trợ khách hoạt động, có số liệu đánh giá để chứng minh hiệu quả so với cách làm không dùng AI.