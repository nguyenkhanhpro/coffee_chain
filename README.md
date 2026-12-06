# Đặc tả và thiết kế hệ thống quản lý chuỗi cửa hàng cà phê tích hợp đặt hàng trực tuyến trên Zalo Mini App

> Phiên bản: 0.1 (bản nháp) · Ngày: 06/12/2026
> Công nghệ: Backend Java (Spring Boot) · Mini App TypeScript (React/ZMP) · PostgreSQL · Redis

---

## 1. Giới thiệu

### 1.1. Mục đích tài liệu
Tài liệu mô tả bài toán, đặc tả yêu cầu và thiết kế hệ thống cho phần mềm quản lý và kinh doanh chuỗi cửa hàng cà phê trên nền tảng Zalo Mini App. Tài liệu là cơ sở để phát triển, kiểm thử và nghiệm thu.

### 1.2. Mục tiêu hệ thống
- Cho phép khách hàng đặt đồ uống trực tuyến ngay trong Zalo, không cần cài thêm ứng dụng.
- Cho phép quản lý và nhân viên tiếp nhận, xử lý đơn hàng theo từng chi nhánh.
- Quản lý tập trung thực đơn, giá, khuyến mãi, khách hàng, nhân viên của toàn chuỗi trên một hệ thống.
- Cung cấp thống kê doanh thu, số lượng đơn theo chi nhánh.
- Dữ liệu đồng bộ giữa các chi nhánh thông qua Backend và cơ sở dữ liệu tập trung.

### 1.3. Phạm vi

| Trong phạm vi | Ngoài phạm vi (giai đoạn này) |
|---|---|
| Mini App khách hàng | Ứng dụng native iOS/Android riêng |
| Mini App quản trị (quản lý, nhân viên) | Quản lý kho nguyên liệu, công thức pha chế |
| Backend REST API, PostgreSQL, Redis | Tính lương, chấm công |
| Đặt hàng, thanh toán, khuyến mãi, theo dõi đơn | Tích hợp máy POS/in bill phần cứng |
| Thống kê doanh thu, đơn hàng theo chi nhánh | Chương trình tích điểm phức tạp (để giai đoạn sau) |

### 1.4. Thuật ngữ

| Thuật ngữ | Giải thích |
|---|---|
| Zalo Mini App | Ứng dụng chạy bên trong Zalo, viết bằng web (React + TypeScript) |
| Chi nhánh (Branch) | Một cửa hàng vật lý thuộc chuỗi |
| Sản phẩm (Product) | Đồ uống/món bán, dùng chung toàn chuỗi |
| Tùy chọn (Option) | Size, đường, đá, topping gắn với sản phẩm |
| Voucher/Khuyến mãi | Chương trình giảm giá theo mã hoặc tự động |
| Zalo ID | Định danh người dùng trong Zalo, dùng để xác thực |
| VND | Đơn vị tiền tệ, lưu dạng số nguyên (đồng) |

---

## 2. Mô tả bài toán

### 2.1. Bối cảnh
Các chuỗi cà phê nhiều chi nhánh thường gặp khó khăn: đơn hàng và khách hàng phân tán theo từng cửa hàng, thực đơn và giá không đồng bộ, khuyến mãi khó áp dụng đồng loạt, chủ chuỗi khó nắm doanh thu tổng hợp. Khách hàng muốn đặt trước để không phải xếp hàng, nhưng ít người muốn cài thêm app riêng. Zalo có sẵn lượng người dùng lớn tại Việt Nam, nên Mini App là kênh tiếp cận phù hợp.

### 2.2. Vấn đề cần giải quyết
1. Khách đặt hàng và thanh toán trực tuyến, chọn đúng chi nhánh, theo dõi trạng thái đơn.
2. Chi nhánh nhận đơn theo thời gian thực, xử lý nhanh, hạn chế sai sót.
3. Chủ chuỗi quản lý thực đơn, giá, khuyến mãi, nhân sự từ một nơi.
4. Dữ liệu nhất quán giữa các chi nhánh, không bán trùng, không dùng voucher vượt giới hạn.

### 2.3. Giải pháp đề xuất
Hệ thống gồm hai Mini App (khách hàng, quản trị) kết nối một Backend duy nhất và cơ sở dữ liệu tập trung.

```mermaid
flowchart LR
    C[Mini App khách hàng] -->|HTTPS REST| API
    A[Mini App quản trị] -->|HTTPS REST + SSE| API
    subgraph Backend
      API[Spring Boot API]
    end
    API --> PG[(PostgreSQL)]
    API --> RD[(Redis)]
    API -->|xác thực token| ZALO[Zalo Open API]
    API -->|tạo/đối soát thanh toán| PAY[Cổng thanh toán]
    PAY -->|webhook| API
```

### 2.4. Đối tượng sử dụng

| Vai trò | Mô tả | Ứng dụng |
|---|---|---|
| Khách hàng (CUSTOMER) | Người đặt đồ uống qua Zalo | Mini App khách hàng |
| Nhân viên (STAFF) | Thu ngân/pha chế tại một chi nhánh | Mini App quản trị |
| Quản lý chi nhánh (BRANCH_MANAGER) | Quản lý một hoặc vài chi nhánh | Mini App quản trị |
| Chủ chuỗi (OWNER) | Toàn quyền toàn hệ thống | Mini App quản trị |

### 2.5. Giả định
- Hình thức nhận hàng giai đoạn 1: **nhận tại quán (pickup)**. Giao tận nơi (delivery) để giai đoạn 2.
- Thanh toán: tiền mặt tại quầy và thanh toán online qua ví/cổng thanh toán được Zalo Mini App hỗ trợ (cần đối chiếu tài liệu Zalo hiện hành).
- Quy mô thiết kế ban đầu: 20–50 chi nhánh, khoảng 10.000 người dùng hoạt động/tháng, cao điểm khoảng 100 đơn/phút toàn hệ thống. Đây là giả định, cần xác nhận.
- Một đơn thuộc đúng một chi nhánh. Giỏ hàng gắn với một chi nhánh.
- Thực đơn dùng chung toàn chuỗi, mỗi chi nhánh có thể bật/tắt món và ghi đè giá.

---

## 3. Yêu cầu chức năng

Độ ưu tiên: **P1** bắt buộc cho bản đầu · **P2** nên có · **P3** để sau.

### 3.1. Mini App khách hàng

| Mã | Chức năng | Mô tả | Ưu tiên |
|---|---|---|---|
| CUS-01 | Đăng nhập bằng Zalo | Cấp quyền, lấy thông tin cơ bản, tự tạo tài khoản lần đầu | P1 |
| CUS-02 | Cập nhật hồ sơ | Tên, số điện thoại (qua cơ chế cấp quyền SĐT của Zalo), địa chỉ | P1 |
| CUS-03 | Xem danh sách cửa hàng | Danh sách chi nhánh, giờ mở cửa, địa chỉ, khoảng cách (nếu cấp quyền vị trí) | P1 |
| CUS-04 | Chọn chi nhánh | Chọn chi nhánh để đặt hàng, ghi nhớ lựa chọn gần nhất | P1 |
| CUS-05 | Xem thực đơn | Theo danh mục, tìm kiếm, hiển thị món hết hàng/ngừng bán | P1 |
| CUS-06 | Tùy chỉnh đồ uống | Chọn size, mức đường, mức đá, topping, ghi chú, số lượng; giá tính theo tùy chọn | P1 |
| CUS-07 | Giỏ hàng | Thêm, sửa, xóa món; tính tạm tính | P1 |
| CUS-08 | Áp dụng khuyến mãi | Nhập mã hoặc chọn từ danh sách ưu đãi khả dụng; kiểm tra điều kiện | P1 |
| CUS-09 | Đặt hàng | Xác nhận đơn, chọn thời gian nhận (ngay/hẹn giờ), ghi chú | P1 |
| CUS-10 | Chọn phương thức thanh toán | Tiền mặt tại quầy hoặc thanh toán online | P1 |
| CUS-11 | Theo dõi trạng thái đơn | Cập nhật trạng thái gần thời gian thực | P1 |
| CUS-12 | Lịch sử mua hàng | Danh sách đơn, chi tiết đơn, đặt lại đơn cũ | P1 |
| CUS-13 | Hủy đơn | Hủy khi đơn chưa được xác nhận/chuẩn bị | P2 |
| CUS-14 | Thông báo | Thông báo đơn sẵn sàng qua Zalo (OA/ZNS nếu có) | P2 |
| CUS-15 | Đánh giá đơn hàng | Chấm sao, nhận xét | P3 |

### 3.2. Mini App quản trị

| Mã | Chức năng | Mô tả | Quyền |
|---|---|---|---|
| ADM-01 | Đăng nhập nhân sự | Xác thực Zalo, đối chiếu tài khoản nhân sự đã được cấp | Tất cả nhân sự |
| ADM-02 | Quản lý chi nhánh | Thêm/sửa/ngừng hoạt động, giờ mở cửa, tọa độ, trạng thái nhận đơn | OWNER |
| ADM-03 | Quản lý danh mục | CRUD danh mục, thứ tự hiển thị | OWNER |
| ADM-04 | Quản lý sản phẩm | CRUD sản phẩm, ảnh, mô tả, nhóm tùy chọn, giá gốc | OWNER |
| ADM-05 | Quản lý giá/bán theo chi nhánh | Bật/tắt món, hết hàng tạm thời, ghi đè giá tại chi nhánh | OWNER, BRANCH_MANAGER (món/trạng thái) |
| ADM-06 | Quản lý đơn hàng | Danh sách theo chi nhánh/trạng thái/thời gian; xem chi tiết | STAFF trở lên |
| ADM-07 | Xử lý đơn | Xác nhận, bắt đầu pha chế, sẵn sàng, hoàn tất, hủy kèm lý do | STAFF trở lên |
| ADM-08 | Nhận đơn mới theo thời gian thực | Hiển thị, âm báo khi có đơn mới | STAFF trở lên |
| ADM-09 | Quản lý khách hàng | Tìm kiếm, xem lịch sử mua, khóa tài khoản | OWNER, BRANCH_MANAGER |
| ADM-10 | Quản lý chương trình khuyến mãi | Tạo mã/chương trình, điều kiện, thời hạn, giới hạn lượt dùng, phạm vi chi nhánh | OWNER |
| ADM-11 | Quản lý tài khoản nhân viên | Mời/tạo, gán chi nhánh, gán vai trò, khóa | OWNER, BRANCH_MANAGER (nhân viên chi nhánh mình) |
| ADM-12 | Phân quyền sử dụng | Vai trò và phạm vi chi nhánh | OWNER |
| ADM-13 | Thống kê doanh thu | Theo ngày/tuần/tháng, theo chi nhánh, so sánh chi nhánh | OWNER (tất cả), BRANCH_MANAGER (chi nhánh mình) |
| ADM-14 | Thống kê đơn hàng | Số đơn, tỷ lệ hủy, giá trị đơn trung bình, sản phẩm bán chạy | OWNER, BRANCH_MANAGER |
| ADM-15 | Nhật ký thao tác | Xem lịch sử thay đổi quan trọng (giá, quyền, trạng thái đơn) | OWNER |

### 3.3. Quy tắc nghiệp vụ chính
- **BR-01** Giá tại thời điểm đặt được **chụp lại (snapshot)** vào đơn; thay đổi giá sau đó không ảnh hưởng đơn cũ.
- **BR-02** Chi nhánh đang đóng cửa hoặc tắt nhận đơn thì không cho đặt.
- **BR-03** Không cho đặt món bị tắt/hết hàng tại chi nhánh đó. Kiểm tra lại lúc tạo đơn.
- **BR-04** Voucher kiểm tra: còn hạn, còn lượt, đạt giá trị tối thiểu, đúng chi nhánh, đúng đối tượng, số lần dùng tối đa mỗi người. Giảm tối đa không vượt tổng tiền hàng.
- **BR-05** Mỗi đơn dùng tối đa một mã giảm giá (có thể mở rộng).
- **BR-06** Đơn thanh toán online chỉ được chuyển sang CONFIRMED khi thanh toán thành công. Đơn tiền mặt vào trạng thái chờ nhân viên xác nhận.
- **BR-07** Đơn PENDING_PAYMENT quá thời hạn (mặc định 15 phút) tự hủy, hoàn lại lượt voucher.
- **BR-08** Khách chỉ hủy được khi đơn ở trạng thái PENDING_PAYMENT hoặc PLACED. Sau đó chỉ nhân viên hủy, bắt buộc có lý do.
- **BR-09** Nhân viên và quản lý chỉ thao tác trên chi nhánh được gán.
- **BR-10** Mọi chuyển trạng thái đơn đều ghi lịch sử (ai, khi nào, từ đâu sang đâu).

---

## 4. Yêu cầu phi chức năng

| Mã | Nhóm | Yêu cầu |
|---|---|---|
| NFR-01 | Hiệu năng | API đọc thực đơn: p95 dưới 300 ms (có cache). API tạo đơn: p95 dưới 800 ms |
| NFR-02 | Hiệu năng | Hỗ trợ cao điểm khoảng 100 đơn/phút (giả định ở mục 2.5) |
| NFR-03 | Sẵn sàng | Mục tiêu uptime 99,5% trong giờ kinh doanh; có bản sao lưu và quy trình khôi phục |
| NFR-04 | Nhất quán | Tạo đơn, dùng voucher, ghi thanh toán nằm trong một giao dịch CSDL; callback thanh toán idempotent |
| NFR-05 | Bảo mật | HTTPS toàn bộ; JWT ngắn hạn; RBAC theo vai trò và chi nhánh; xác thực chữ ký webhook thanh toán |
| NFR-06 | Bảo mật | Số điện thoại và dữ liệu cá nhân che một phần ở giao diện quản trị, không ghi log thô; tuân thủ quy định bảo vệ dữ liệu cá nhân tại Việt Nam |
| NFR-07 | Bảo mật | Chống lạm dụng: giới hạn tần suất (rate limit), kiểm tra đầu vào, chống tấn công phổ biến (OWASP Top 10) |
| NFR-08 | Khả năng mở rộng | Backend stateless, chạy nhiều instance phía sau load balancer; trạng thái nằm ở PostgreSQL/Redis |
| NFR-09 | Giám sát | Log có cấu trúc, correlation id mỗi request, metric (Prometheus/Micrometer), cảnh báo lỗi |
| NFR-10 | Trải nghiệm | Mini App tải lần đầu nhanh, ảnh tối ưu, hoạt động tốt trên mạng di động yếu, giao diện tiếng Việt |
| NFR-11 | Bảo trì | Mã nguồn có test tự động, migration CSDL có version (Flyway), tài liệu OpenAPI |
| NFR-12 | Kiểm toán | Lưu nhật ký thay đổi giá, quyền, trạng thái đơn tối thiểu 12 tháng |

---

## 5. Kiến trúc hệ thống

### 5.1. Lựa chọn kiến trúc
**Modular monolith** trên Spring Boot: một ứng dụng triển khai duy nhất, chia module rõ ràng. Lý do: đội nhỏ, nghiệp vụ gắn chặt (đơn - thanh toán - khuyến mãi), cần giao dịch CSDL nhất quán, vận hành đơn giản. Có thể tách microservice sau nếu cần, vì ranh giới module đã rõ.

### 5.2. Sơ đồ thành phần

```mermaid
flowchart TB
    subgraph Client[Zalo]
      M1[Mini App khách hàng<br/>React + TypeScript + zmp-sdk]
      M2[Mini App quản trị<br/>React + TypeScript + zmp-sdk]
    end

    LB[Nginx / API Gateway<br/>TLS, rate limit]

    subgraph App[Spring Boot - modular monolith]
      AUTH[auth]
      USR[user]
      BR[branch]
      CAT[catalog]
      CART[cart]
      ORD[order]
      PAYM[payment]
      PRO[promotion]
      RPT[report]
      NOTI[notification]
    end

    PG[(PostgreSQL<br/>primary + replica)]
    RD[(Redis)]
    ZALO[Zalo Open API]
    PG2[Cổng thanh toán]
    OBJ[Lưu trữ ảnh<br/>S3/MinIO + CDN]

    M1 --> LB
    M2 --> LB
    LB --> App
    App --> PG
    App --> RD
    AUTH --> ZALO
    PAYM <--> PG2
    CAT --> OBJ
```

### 5.3. Công nghệ

| Lớp | Công nghệ | Ghi chú |
|---|---|---|
| Mini App | TypeScript, React, Zalo Mini App SDK (zmp-sdk, zmp-ui) | Hai dự án riêng: customer và admin, dùng chung thư viện kiểu dữ liệu |
| Quản lý state phía client | React Query (dữ liệu server) + Zustand/Jotai (giỏ hàng, UI) | Giảm gọi API lặp |
| Backend | Java 21, Spring Boot 3, Spring Web, Spring Security, Spring Data JPA | REST + SSE |
| Migration | Flyway | Quản lý version schema |
| CSDL chính | PostgreSQL 16 | Dữ liệu giao dịch |
| Cache/đồng bộ | Redis 7 | Cache, session, khóa, pub/sub, rate limit |
| Tài liệu API | springdoc-openapi | Sinh client TypeScript từ OpenAPI |
| Kiểm thử | JUnit 5, Testcontainers (PostgreSQL, Redis), Vitest/Jest cho Mini App | |
| Hạ tầng | Docker, Docker Compose (giai đoạn đầu), GitHub Actions CI/CD | Có thể lên Kubernetes sau |
| Giám sát | Micrometer + Prometheus + Grafana, log tập trung | |

> Lưu ý: tên API cụ thể của Zalo Mini App SDK (lấy access token, lấy số điện thoại, thanh toán) cần đối chiếu tài liệu Zalo tại thời điểm phát triển vì có thể thay đổi.

### 5.4. Cấu trúc module Backend
Mỗi module có các lớp: `api` (controller, DTO) → `service` (nghiệp vụ) → `repository` → `domain` (entity). Module chỉ gọi nhau qua interface service, không truy cập repository của module khác.

| Module | Trách nhiệm |
|---|---|
| auth | Xác thực Zalo, cấp/làm mới JWT, RBAC |
| user | Khách hàng, nhân sự, vai trò, gán chi nhánh |
| branch | Chi nhánh, giờ mở cửa, trạng thái nhận đơn |
| catalog | Danh mục, sản phẩm, nhóm tùy chọn, giá theo chi nhánh |
| cart | Giỏ hàng (Redis), tính tạm tính |
| order | Tạo đơn, máy trạng thái, lịch sử, SSE |
| payment | Khởi tạo thanh toán, webhook, đối soát |
| promotion | Chương trình, voucher, kiểm tra điều kiện, ghi lượt dùng |
| report | Truy vấn thống kê |
| notification | Thông báo thời gian thực và qua Zalo |

---

## 6. Thiết kế cơ sở dữ liệu PostgreSQL

### 6.1. Quy ước
- Khóa chính `id BIGINT` (identity) hoặc `UUID` cho bảng công khai; mã đơn hiển thị riêng (`order_code`).
- Tiền: `BIGINT` đơn vị đồng, không dùng số thực.
- Thời gian: `TIMESTAMPTZ`, lưu UTC, hiển thị theo `Asia/Ho_Chi_Minh`.
- Mọi bảng có `created_at`, `updated_at`; bảng danh mục dùng cờ `is_active` thay vì xóa cứng.
- Tên bảng/cột `snake_case`, số nhiều cho bảng.

### 6.2. Sơ đồ quan hệ (rút gọn)

```mermaid
erDiagram
    USERS ||--o{ STAFF_ASSIGNMENTS : "được gán"
    BRANCHES ||--o{ STAFF_ASSIGNMENTS : "có nhân sự"
    CATEGORIES ||--o{ PRODUCTS : "chứa"
    PRODUCTS ||--o{ PRODUCT_OPTION_GROUPS : "có nhóm tùy chọn"
    OPTION_GROUPS ||--o{ OPTIONS : "gồm"
    PRODUCTS ||--o{ BRANCH_PRODUCTS : "bán tại"
    BRANCHES ||--o{ BRANCH_PRODUCTS : "bán"
    USERS ||--o{ ORDERS : "đặt"
    BRANCHES ||--o{ ORDERS : "nhận"
    ORDERS ||--|{ ORDER_ITEMS : "gồm"
    ORDER_ITEMS ||--o{ ORDER_ITEM_OPTIONS : "tùy chọn"
    ORDERS ||--o{ PAYMENTS : "thanh toán"
    ORDERS ||--o{ ORDER_STATUS_HISTORY : "lịch sử"
    PROMOTIONS ||--o{ PROMOTION_USAGES : "lượt dùng"
    ORDERS ||--o| PROMOTION_USAGES : "áp dụng"
    PROMOTIONS ||--o{ PROMOTION_BRANCHES : "phạm vi"
    BRANCHES ||--o{ PROMOTION_BRANCHES : ""
```

### 6.3. Danh sách bảng

| Nhóm | Bảng |
|---|---|
| Người dùng | `users`, `staff_assignments` |
| Chi nhánh | `branches`, `branch_hours` |
| Thực đơn | `categories`, `products`, `option_groups`, `options`, `product_option_groups`, `branch_products` |
| Đơn hàng | `orders`, `order_items`, `order_item_options`, `order_status_history` |
| Thanh toán | `payments` |
| Khuyến mãi | `promotions`, `promotion_branches`, `promotion_usages` |
| Hệ thống | `audit_logs`, `notifications` |

### 6.4. Chi tiết các bảng chính

#### `users`
| Cột | Kiểu | Ghi chú |
|---|---|---|
| id | BIGINT PK | |
| zalo_id | VARCHAR(64) UNIQUE NOT NULL | Định danh Zalo (theo ứng dụng) |
| full_name | VARCHAR(150) | |
| phone | VARCHAR(20) | Có thể null; index |
| avatar_url | TEXT | |
| user_type | VARCHAR(20) | `CUSTOMER` hoặc `STAFF` |
| status | VARCHAR(20) | `ACTIVE`, `LOCKED` |
| last_login_at | TIMESTAMPTZ | |

#### `staff_assignments`
| Cột | Kiểu | Ghi chú |
|---|---|---|
| id | BIGINT PK | |
| user_id | BIGINT FK users | |
| branch_id | BIGINT FK branches | Null với OWNER (toàn chuỗi) |
| role | VARCHAR(30) | `OWNER`, `BRANCH_MANAGER`, `STAFF` |
| is_active | BOOLEAN | |
| UNIQUE | (user_id, branch_id, role) | |

#### `branches`
| Cột | Kiểu | Ghi chú |
|---|---|---|
| id | BIGINT PK | |
| code | VARCHAR(20) UNIQUE | Dùng trong mã đơn |
| name | VARCHAR(150) | |
| address | TEXT | |
| latitude, longitude | NUMERIC(9,6) | Tính khoảng cách |
| phone | VARCHAR(20) | |
| is_accepting_orders | BOOLEAN | Bật/tắt nhận đơn nhanh |
| status | VARCHAR(20) | `ACTIVE`, `INACTIVE` |

`branch_hours(branch_id, day_of_week, open_time, close_time)` lưu giờ mở cửa theo ngày trong tuần.

#### `categories`, `products`
`categories(id, name, sort_order, is_active)`.

| Cột `products` | Kiểu | Ghi chú |
|---|---|---|
| id | BIGINT PK | |
| category_id | BIGINT FK | |
| name | VARCHAR(200) | |
| description | TEXT | |
| image_url | TEXT | |
| base_price | BIGINT | Giá gốc (VND) |
| is_active | BOOLEAN | Ngừng bán toàn chuỗi |
| sort_order | INT | |

#### Tùy chọn đồ uống
- `option_groups(id, name, selection_type, min_select, max_select)`: ví dụ "Size" (chọn 1), "Đường" (chọn 1), "Topping" (chọn 0–3). `selection_type` = `SINGLE` hoặc `MULTIPLE`.
- `options(id, group_id, name, extra_price, sort_order, is_active)`: ví dụ "Size L" +10.000, "Trân châu" +8.000.
- `product_option_groups(product_id, group_id, sort_order)`: gắn nhóm tùy chọn với sản phẩm.

#### `branch_products`
| Cột | Kiểu | Ghi chú |
|---|---|---|
| branch_id | BIGINT FK | PK ghép |
| product_id | BIGINT FK | PK ghép |
| is_available | BOOLEAN | Bật/tắt, hết hàng tạm thời |
| price_override | BIGINT NULL | Null = dùng `base_price` |

Giá hiệu lực = `COALESCE(price_override, base_price)`. Nếu chưa có dòng `branch_products` thì mặc định xem là bán được (hoặc quy định ngược lại, cần chốt).

#### `orders`
| Cột | Kiểu | Ghi chú |
|---|---|---|
| id | BIGINT PK | |
| order_code | VARCHAR(32) UNIQUE | Ví dụ `HN01-261206-0012` |
| user_id | BIGINT FK | |
| branch_id | BIGINT FK | |
| status | VARCHAR(30) | Xem 9.2 |
| fulfillment_type | VARCHAR(20) | `PICKUP` (giai đoạn 1), `DELIVERY` (sau) |
| scheduled_at | TIMESTAMPTZ NULL | Hẹn giờ nhận |
| subtotal | BIGINT | Tổng tiền hàng |
| discount_amount | BIGINT | Tiền giảm |
| total_amount | BIGINT | Phải trả = subtotal - discount |
| promotion_id | BIGINT NULL | |
| payment_method | VARCHAR(20) | `CASH`, `ONLINE` |
| payment_status | VARCHAR(20) | `UNPAID`, `PAID`, `REFUNDED`, `FAILED` |
| customer_note | TEXT | |
| cancel_reason | TEXT | |
| idempotency_key | VARCHAR(64) | UNIQUE (user_id, idempotency_key) |
| placed_at, completed_at | TIMESTAMPTZ | |

Index gợi ý: `(branch_id, status, created_at DESC)`, `(user_id, created_at DESC)`, `(branch_id, created_at)` phục vụ thống kê.

#### `order_items`, `order_item_options`
- `order_items(id, order_id, product_id, product_name, unit_price, quantity, line_total, note)`: **snapshot** tên và đơn giá (đã gồm phụ thu tùy chọn).
- `order_item_options(id, order_item_id, option_id, group_name, option_name, extra_price)`: snapshot tùy chọn đã chọn.

#### `order_status_history`
`(id, order_id, from_status, to_status, changed_by_user_id, note, created_at)`.

#### `payments`
| Cột | Kiểu | Ghi chú |
|---|---|---|
| id | BIGINT PK | |
| order_id | BIGINT FK | |
| provider | VARCHAR(30) | `CASH`, `ZALOPAY`, ... |
| amount | BIGINT | |
| status | VARCHAR(20) | `PENDING`, `SUCCESS`, `FAILED`, `REFUNDED` |
| provider_txn_id | VARCHAR(100) | UNIQUE theo provider, dùng chống xử lý trùng |
| raw_payload | JSONB | Lưu callback để đối soát |
| paid_at | TIMESTAMPTZ | |

#### `promotions`
| Cột | Kiểu | Ghi chú |
|---|---|---|
| id | BIGINT PK | |
| code | VARCHAR(40) UNIQUE NULL | Null nếu tự động áp dụng |
| name, description | | |
| discount_type | VARCHAR(20) | `PERCENT`, `FIXED` |
| discount_value | BIGINT | % hoặc số tiền |
| max_discount | BIGINT NULL | Trần giảm khi theo % |
| min_order_amount | BIGINT | |
| start_at, end_at | TIMESTAMPTZ | |
| total_limit | INT NULL | Tổng lượt |
| per_user_limit | INT NULL | Lượt mỗi khách |
| used_count | INT | Tăng khi dùng |
| apply_all_branches | BOOLEAN | Nếu false dùng `promotion_branches` |
| is_active | BOOLEAN | |

`promotion_usages(id, promotion_id, user_id, order_id, discount_amount, status, created_at)` với `status` = `RESERVED`, `CONSUMED`, `RELEASED`.

#### `audit_logs`
`(id, actor_user_id, action, entity_type, entity_id, before JSONB, after JSONB, ip, created_at)`.

### 6.5. Ràng buộc và chỉ mục quan trọng
- `UNIQUE(zalo_id)` trên `users`.
- `UNIQUE(provider, provider_txn_id)` trên `payments` để callback lặp không tạo bản ghi mới.
- `UNIQUE(user_id, idempotency_key)` trên `orders` để chống tạo đơn trùng khi người dùng bấm nhiều lần.
- `CHECK` đảm bảo `total_amount = subtotal - discount_amount` và các giá trị tiền không âm.
- Dùng `SELECT ... FOR UPDATE` hoặc cập nhật có điều kiện (`UPDATE ... WHERE used_count < total_limit`) khi tiêu thụ voucher.
- Cân nhắc phân vùng `orders` theo tháng khi dữ liệu lớn.

---

## 7. Thiết kế Redis

Redis **không là nguồn dữ liệu chính** (trừ giỏ hàng tạm); mọi dữ liệu quan trọng nằm ở PostgreSQL.

| Mục đích | Key | Kiểu | TTL | Ghi chú |
|---|---|---|---|---|
| Cache thực đơn theo chi nhánh | `menu:v1:branch:{branchId}` | String (JSON) | 10 phút | Xóa khi sửa sản phẩm/giá/trạng thái |
| Cache danh sách chi nhánh | `branches:v1:list` | String (JSON) | 30 phút | |
| Refresh token / phiên | `auth:refresh:{jti}` | Hash | 30 ngày | Cho phép thu hồi |
| Danh sách token bị thu hồi | `auth:revoked:{jti}` | String | Đến khi token hết hạn | Khi khóa tài khoản/đăng xuất |
| Giỏ hàng | `cart:{userId}:{branchId}` | Hash/JSON | 7 ngày | Chỉ lưu tạm; ghi vào DB khi đặt đơn |
| Số thứ tự đơn trong ngày | `seq:order:{branchCode}:{yyyyMMdd}` | String (INCR) | 2 ngày | Sinh `order_code` |
| Khóa phân tán | `lock:order:{orderId}` | String (SET NX PX) | 10 giây | Chặn xử lý đồng thời đổi trạng thái |
| Khóa voucher | `lock:promo:{promoId}:{userId}` | String | 5 giây | Tránh dùng quá lượt khi bấm đồng thời |
| Idempotency | `idem:{userId}:{key}` | String (orderId) | 24 giờ | Lớp chặn nhanh trước DB |
| Rate limit | `rl:{route}:{userId hoặc ip}` | String (INCR) | 1 phút | Giới hạn gọi API |
| Thông báo đơn thời gian thực | channel `orders:branch:{branchId}` | Pub/Sub | - | Phát sự kiện đơn mới/đổi trạng thái tới các instance, rồi đẩy qua SSE |
| Cache thống kê | `stats:rev:{branchId}:{yyyyMMdd}` | Hash | 5 phút (ngày hiện tại) | Ngày đã qua có thể cache lâu hơn |

Quy ước: tiền tố theo module, có phiên bản (`v1`) để đổi cấu trúc cache không cần xóa tay. Mọi key đều có TTL, trừ bộ đếm cần thiết.

Chiến lược cache thực đơn: cache-aside; khi quản trị sửa dữ liệu thì xóa key liên quan (cache invalidation) và phát sự kiện để các instance khác cập nhật.

Độ bền: bật AOF hoặc dùng Redis có replica. Nếu Redis lỗi, hệ thống phải hạ cấp an toàn: đọc thẳng DB, bỏ qua cache; giỏ hàng chuyển sang lưu trên client cho đến khi Redis phục hồi.

---

## 8. Thiết kế API

### 8.1. Quy ước
- Base path `/api/v1`. Khách hàng: `/api/v1/...`. Quản trị: `/api/v1/admin/...`.
- JSON, mã hóa UTF-8. Phân trang: `?page=0&size=20`, trả `{items, page, size, total}`.
- Mã lỗi thống nhất: `{ "code": "PROMO_EXPIRED", "message": "...", "details": {...}, "traceId": "..." }`.
- Tạo đơn bắt buộc header `Idempotency-Key`.
- Xác thực: `Authorization: Bearer <JWT>`.

### 8.2. Xác thực Zalo

```mermaid
sequenceDiagram
    participant M as Mini App
    participant B as Backend
    participant Z as Zalo Open API
    M->>M: Lấy access token Zalo bằng SDK (đã được người dùng cấp quyền)
    M->>B: POST /auth/zalo {accessToken}
    B->>Z: Xác thực token, lấy thông tin người dùng
    Z-->>B: zalo_id, tên, ảnh
    B->>B: Tìm/tạo user, xác định vai trò (khách hay nhân sự)
    B-->>M: accessJWT (15-30 phút) + refreshToken
    M->>B: Gọi API kèm JWT
```

Backend **không tin** `zalo_id` do client gửi lên; chỉ tin kết quả từ Zalo. Số điện thoại lấy qua cơ chế của Zalo (token SĐT được giải mã phía server bằng khóa bí mật của Mini App). Khóa bí mật chỉ nằm ở server.

Nhân sự: sau khi xác thực Zalo, backend đối chiếu `staff_assignments`. Chủ chuỗi/quản lý tạo lời mời (mã mời một lần hoặc số điện thoại); nhân sự đăng nhập lần đầu để liên kết `zalo_id`.

### 8.3. Phân quyền

| Vai trò | Phạm vi dữ liệu |
|---|---|
| CUSTOMER | Chỉ dữ liệu của chính mình |
| STAFF | Đơn của chi nhánh được gán; đổi trạng thái đơn; bật/tắt món hết hàng (tùy cấu hình) |
| BRANCH_MANAGER | STAFF + nhân viên, thống kê, khách hàng của chi nhánh mình |
| OWNER | Toàn chuỗi |

Kiểm tra quyền ở tầng service bằng `@PreAuthorize` kèm kiểm tra `branchId` thuộc tập chi nhánh của người dùng, không chỉ dựa vào URL.

### 8.4. API khách hàng

| Method | Endpoint | Mô tả | Mã |
|---|---|---|---|
| POST | `/auth/zalo` | Đăng nhập bằng token Zalo | CUS-01 |
| POST | `/auth/refresh` | Làm mới JWT | CUS-01 |
| GET | `/me` | Hồ sơ cá nhân | CUS-02 |
| PUT | `/me` | Cập nhật hồ sơ | CUS-02 |
| POST | `/me/phone` | Gửi token SĐT từ Zalo để lưu số | CUS-02 |
| GET | `/branches` | Danh sách chi nhánh (`?lat=&lng=` để sắp xếp gần nhất) | CUS-03 |
| GET | `/branches/{id}` | Chi tiết chi nhánh | CUS-03 |
| GET | `/branches/{id}/menu` | Thực đơn tại chi nhánh (danh mục, món, tùy chọn, giá hiệu lực) | CUS-05 |
| GET | `/branches/{id}/menu/search?q=` | Tìm món | CUS-05 |
| GET | `/products/{id}` | Chi tiết món và nhóm tùy chọn | CUS-06 |
| GET | `/cart?branchId=` | Xem giỏ | CUS-07 |
| PUT | `/cart/items` | Thêm/sửa món trong giỏ | CUS-07 |
| DELETE | `/cart/items/{itemId}` | Xóa món | CUS-07 |
| DELETE | `/cart?branchId=` | Xóa giỏ | CUS-07 |
| GET | `/promotions?branchId=` | Ưu đãi khả dụng | CUS-08 |
| POST | `/cart/promotion` | Áp mã, trả tạm tính đã giảm | CUS-08 |
| POST | `/orders` | Tạo đơn từ giỏ (header `Idempotency-Key`) | CUS-09 |
| POST | `/orders/{id}/payment` | Khởi tạo thanh toán online | CUS-10 |
| GET | `/orders/{id}` | Chi tiết và trạng thái đơn | CUS-11 |
| GET | `/orders/{id}/events` | SSE theo dõi trạng thái (hoặc polling) | CUS-11 |
| GET | `/orders` | Lịch sử đơn | CUS-12 |
| POST | `/orders/{id}/cancel` | Hủy đơn | CUS-13 |
| POST | `/payments/webhook/{provider}` | Webhook từ cổng thanh toán (không dùng JWT, xác thực chữ ký) | CUS-10 |

### 8.5. API quản trị

| Method | Endpoint | Mô tả | Mã |
|---|---|---|---|
| POST | `/admin/auth/zalo` | Đăng nhập nhân sự | ADM-01 |
| GET/POST/PUT | `/admin/branches`, `/admin/branches/{id}` | Quản lý chi nhánh | ADM-02 |
| PATCH | `/admin/branches/{id}/accepting-orders` | Bật/tắt nhận đơn | ADM-02 |
| GET/POST/PUT/DELETE | `/admin/categories` | Quản lý danh mục | ADM-03 |
| GET/POST/PUT | `/admin/products`, `/admin/products/{id}` | Quản lý sản phẩm | ADM-04 |
| GET/POST/PUT | `/admin/option-groups` | Nhóm và giá trị tùy chọn | ADM-04 |
| POST | `/admin/uploads/image` | Tải ảnh sản phẩm | ADM-04 |
| GET | `/admin/branches/{id}/products` | Món và giá tại chi nhánh | ADM-05 |
| PUT | `/admin/branches/{id}/products/{productId}` | Bật/tắt, ghi đè giá | ADM-05 |
| GET | `/admin/orders?branchId=&status=&from=&to=` | Danh sách đơn | ADM-06 |
| GET | `/admin/orders/{id}` | Chi tiết đơn | ADM-06 |
| POST | `/admin/orders/{id}/transition` | Đổi trạng thái `{toStatus, note}` | ADM-07 |
| GET | `/admin/branches/{id}/orders/stream` | SSE đơn mới/đổi trạng thái | ADM-08 |
| GET | `/admin/customers`, `/admin/customers/{id}` | Khách hàng | ADM-09 |
| PATCH | `/admin/customers/{id}/status` | Khóa/mở khóa | ADM-09 |
| GET/POST/PUT | `/admin/promotions` | Khuyến mãi | ADM-10 |
| PATCH | `/admin/promotions/{id}/active` | Bật/tắt chương trình | ADM-10 |
| GET/POST/PUT | `/admin/staff` | Tài khoản nhân viên | ADM-11 |
| POST | `/admin/staff/invitations` | Tạo lời mời | ADM-11 |
| PUT | `/admin/staff/{id}/assignments` | Gán chi nhánh và vai trò | ADM-12 |
| GET | `/admin/reports/revenue?branchId=&from=&to=&groupBy=day` | Doanh thu | ADM-13 |
| GET | `/admin/reports/orders` | Thống kê đơn | ADM-14 |
| GET | `/admin/reports/top-products` | Sản phẩm bán chạy | ADM-14 |
| GET | `/admin/audit-logs` | Nhật ký | ADM-15 |

### 8.6. Ví dụ: tạo đơn

Yêu cầu:
```http
POST /api/v1/orders
Idempotency-Key: 7c1f2b0a-...
Authorization: Bearer <JWT>

{
  "branchId": 3,
  "fulfillmentType": "PICKUP",
  "scheduledAt": null,
  "paymentMethod": "ONLINE",
  "promotionCode": "CAFE10",
  "note": "Ít ngọt",
  "items": [
    { "productId": 12, "quantity": 2, "optionIds": [101, 105], "note": "" }
  ]
}
```

Phản hồi:
```json
{
  "id": 9001,
  "orderCode": "HN03-261206-0012",
  "status": "PENDING_PAYMENT",
  "subtotal": 90000,
  "discountAmount": 9000,
  "totalAmount": 81000,
  "paymentStatus": "UNPAID"
}
```

Backend **tự tính lại** toàn bộ giá từ dữ liệu trong DB; không tin giá do client gửi.

---

## 9. Luồng nghiệp vụ chính

### 9.1. Đặt hàng và thanh toán

```mermaid
sequenceDiagram
    participant K as Khách (Mini App)
    participant B as Backend
    participant DB as PostgreSQL
    participant R as Redis
    participant P as Cổng thanh toán
    participant N as Nhân viên (Mini App admin)

    K->>B: POST /orders (Idempotency-Key)
    B->>R: Kiểm tra idem key
    B->>DB: BEGIN
    B->>DB: Kiểm tra chi nhánh, món, tính lại giá
    B->>DB: Kiểm tra và giữ lượt voucher
    B->>R: INCR số thứ tự -> order_code
    B->>DB: Ghi orders, order_items, status_history
    B->>DB: COMMIT
    alt Thanh toán online
        B-->>K: Đơn PENDING_PAYMENT
        K->>B: POST /orders/{id}/payment
        B->>P: Tạo giao dịch
        P-->>K: Mở thanh toán
        P->>B: Webhook thành công
        B->>DB: payments SUCCESS, đơn -> PLACED (idempotent)
    else Tiền mặt
        B->>DB: Đơn -> PLACED
    end
    B->>R: PUBLISH orders:branch:{id}
    R-->>N: SSE đơn mới
    N->>B: Xác nhận, pha chế, sẵn sàng, hoàn tất
    B-->>K: SSE cập nhật trạng thái
```

### 9.2. Máy trạng thái đơn

```mermaid
stateDiagram-v2
    [*] --> PENDING_PAYMENT: đặt đơn online
    [*] --> PLACED: đặt đơn tiền mặt
    PENDING_PAYMENT --> PLACED: thanh toán thành công
    PENDING_PAYMENT --> CANCELLED: quá hạn/khách hủy/thanh toán lỗi
    PLACED --> CONFIRMED: nhân viên xác nhận
    PLACED --> CANCELLED: khách hoặc nhân viên hủy
    CONFIRMED --> PREPARING: bắt đầu pha chế
    CONFIRMED --> CANCELLED: nhân viên hủy (có lý do)
    PREPARING --> READY: pha chế xong
    PREPARING --> CANCELLED: nhân viên hủy (có lý do)
    READY --> COMPLETED: khách nhận hàng
    READY --> CANCELLED: khách không đến nhận
    COMPLETED --> [*]
    CANCELLED --> [*]
```

| Chuyển trạng thái | Ai được thực hiện |
|---|---|
| PENDING_PAYMENT → PLACED | Hệ thống (webhook thanh toán) |
| PLACED → CONFIRMED → PREPARING → READY → COMPLETED | STAFF trở lên tại chi nhánh |
| → CANCELLED | Khách (chỉ ở PENDING_PAYMENT, PLACED); nhân sự (mọi bước, cần lý do) |
| PENDING_PAYMENT quá hạn → CANCELLED | Hệ thống (job định kỳ) |

Mọi chuyển trạng thái: khóa bản ghi (hoặc `lock:order:{id}`), kiểm tra bảng chuyển hợp lệ, ghi `order_status_history`, phát sự kiện.

### 9.3. Áp dụng khuyến mãi
1. Tải chương trình theo mã, kiểm tra `is_active`, thời hạn, chi nhánh, giá trị tối thiểu.
2. Kiểm tra lượt mỗi khách và tổng lượt.
3. Tính giảm: `PERCENT` = `min(subtotal * value / 100, max_discount)`; `FIXED` = `value`; luôn `<= subtotal`.
4. Khi tạo đơn: tăng `used_count` bằng câu lệnh có điều kiện, ghi `promotion_usages` trạng thái `RESERVED`.
5. Đơn thanh toán/được xác nhận: chuyển `CONSUMED`. Đơn bị hủy: chuyển `RELEASED` và giảm `used_count`.

### 9.4. Job nền

| Job | Chu kỳ | Việc |
|---|---|---|
| Hủy đơn quá hạn thanh toán | 1 phút | Đơn PENDING_PAYMENT quá 15 phút → CANCELLED, nhả voucher |
| Đối soát thanh toán | 5 phút | Kiểm tra giao dịch PENDING lâu với cổng thanh toán |
| Hủy đơn bị bỏ quên | 5 phút | Đơn READY quá thời hạn (cấu hình) → nhắc hoặc hủy |
| Làm nóng/xóa cache thống kê | Hằng ngày | |

Với nhiều instance backend, dùng khóa phân tán (ShedLock trên PostgreSQL hoặc Redis) để mỗi job chỉ chạy một nơi.

---

## 10. Cấu trúc dự án, triển khai và kế hoạch

### 10.1. Cấu trúc mã nguồn (monorepo)

```
coffee-chain/
├─ backend/                      # Spring Boot
│  ├─ src/main/java/com/example/coffee/
│  │  ├─ auth/ user/ branch/ catalog/ cart/
│  │  ├─ order/ payment/ promotion/ report/ notification/
│  │  └─ common/                 # lỗi, bảo mật, cấu hình, tiện ích
│  ├─ src/main/resources/db/migration/   # Flyway V1__init.sql ...
│  └─ src/test/
├─ miniapp-customer/             # TypeScript, React, zmp-sdk
│  └─ src/{pages,components,hooks,api,store}
├─ miniapp-admin/                # TypeScript, React, zmp-sdk
│  └─ src/{pages,components,hooks,api,store}
├─ packages/api-client/          # client TS sinh từ OpenAPI, dùng chung
├─ deploy/                       # docker-compose, nginx, scripts
└─ docs/                         # tài liệu này, ADR
```

### 10.2. Môi trường và triển khai

| Môi trường | Mục đích |
|---|---|
| dev | Máy lập trình viên, Docker Compose (PostgreSQL, Redis) |
| staging | Kiểm thử tích hợp với Zalo (Mini App phiên bản thử) và cổng thanh toán sandbox |
| production | Chạy thật, sao lưu, giám sát |

- CI: build, test (Testcontainers), kiểm tra lint, quét lỗ hổng phụ thuộc.
- CD: build image Docker, triển khai tự động lên staging, duyệt tay lên production.
- Mini App được đóng gói và đưa lên Zalo để duyệt theo quy trình của nền tảng; chuẩn bị thời gian chờ duyệt trong kế hoạch.
- Sao lưu PostgreSQL hằng ngày kèm WAL archiving; kiểm tra khôi phục định kỳ.
- Cấu hình bí mật (khóa Zalo, khóa cổng thanh toán, JWT secret) để trong biến môi trường/secret manager, không commit vào mã nguồn.

### 10.3. Kế hoạch thực hiện đề xuất

| Giai đoạn | Nội dung | Thời lượng gợi ý |
|---|---|---|
| 0. Chuẩn bị | Chốt yêu cầu, đăng ký Mini App/OA Zalo, thiết kế giao diện, dựng hạ tầng dev | 1–2 tuần |
| 1. Nền tảng | Khung dự án, xác thực Zalo, người dùng, phân quyền, chi nhánh | 2 tuần |
| 2. Thực đơn | Danh mục, sản phẩm, tùy chọn, giá theo chi nhánh, cache; màn xem thực đơn | 2 tuần |
| 3. Đặt hàng | Giỏ hàng, tạo đơn, máy trạng thái, màn xử lý đơn của nhân viên, SSE | 3 tuần |
| 4. Thanh toán và khuyến mãi | Tích hợp thanh toán, webhook, voucher | 2–3 tuần |
| 5. Thống kê và hoàn thiện | Báo cáo, nhật ký, tối ưu, kiểm thử tải, bảo mật | 2 tuần |
| 6. Triển khai | Thử nghiệm thí điểm tại 1–2 chi nhánh, sửa lỗi, mở rộng | 2 tuần |

Tổng khoảng 14–16 tuần cho đội nhỏ (khoảng 3–4 người). Con số mang tính ước lượng.

### 10.4. Kiểm thử
- Backend: unit test cho tính giá, voucher, máy trạng thái; integration test với Testcontainers; test đồng thời cho dùng voucher và webhook lặp.
- Mini App: test thành phần chính (giỏ hàng, chọn tùy chọn), kiểm thử thủ công trên Zalo thật (iOS, Android).
- Tải: kịch bản 100 đơn/phút, đo p95 và tỷ lệ lỗi.
- Bảo mật: kiểm tra phân quyền theo chi nhánh, thử truy cập chéo dữ liệu.

### 10.5. Rủi ro

| Rủi ro | Giảm thiểu |
|---|---|
| Thay đổi API/chính sách của Zalo Mini App | Đóng gói truy cập Zalo trong một module, đọc tài liệu mới nhất, có môi trường thử |
| Thời gian Zalo duyệt Mini App | Nộp duyệt sớm, chuẩn bị đầy đủ thông tin pháp lý |
| Webhook thanh toán bị trùng/mất | Idempotent, job đối soát |
| Nhân viên quên xử lý đơn mới | Âm báo, cảnh báo đơn chờ lâu, tự động nhắc |
| Redis lỗi | Hạ cấp đọc DB, không để Redis là nguồn dữ liệu duy nhất |

---

## 11. Câu hỏi cần chốt

1. Có giao hàng tận nơi trong phạm vi đề tài không, hay chỉ nhận tại quán?
2. Phương thức thanh toán online cụ thể cần hỗ trợ (ZaloPay, ngân hàng, ví khác) và có cần hoàn tiền tự động không?
3. Có chương trình tích điểm/hạng thành viên trong bản đầu không?
4. Giá có khác nhau theo chi nhánh thường xuyên không (quyết định mức độ ưu tiên của ghi đè giá)?
5. Có cần quản lý tồn kho nguyên liệu, hay chỉ bật/tắt món thủ công?
6. Có cần gửi thông báo ra khỏi Mini App (Zalo OA/ZNS) không, và ngân sách cho kênh này?
7. Số chi nhánh và lượng đơn dự kiến thực tế để chốt mục tiêu hiệu năng.
8. Chính sách hủy/hoàn tiền khi khách không đến nhận hàng.