# Coffee Chain

Hệ thống quản lý chuỗi cửa hàng cà phê tích hợp đặt hàng trực tuyến trên Zalo Mini App. Có tích điểm/hạng thành viên, gợi ý món và chatbot tiếng Việt hỗ trợ đặt hàng và chăm sóc khách hàng.

> Đồ án tốt nghiệp. Trạng thái: **đang xây dựng** (đã dựng cấu trúc dự án và môi trường phát triển).

## Chức năng chính

- **Khách hàng (Mini App):** đăng nhập Zalo, chọn chi nhánh, xem thực đơn, tùy chỉnh đồ uống, giỏ hàng, mã giảm giá, đặt hàng (nhận tại quán hoặc giao tận nơi), thanh toán trước bằng Zalo Checkout SDK, theo dõi đơn, tích điểm và hạng thành viên.
- **Nhân viên, quản lý, chủ chuỗi (Mini App):** nhận và xử lý đơn thời gian thực, quản lý chi nhánh, thực đơn, khuyến mãi, nhân sự, phân quyền, thống kê doanh thu.
- **AI:** gợi ý món cá nhân hóa; chatbot tiếng Việt đặt hàng tự động và hỗ trợ khách (mô hình NLP tự tinh chỉnh).

Quy định chính: thanh toán trước cho mọi đơn, không hoàn tiền.

## Cấu trúc thư mục

```
coffee_chain/
├─ backend/            # Java, Spring Boot: toàn bộ nghiệp vụ, REST API
├─ miniapp-customer/   # Zalo Mini App cho khách hàng (TypeScript, React)
├─ miniapp-staff/      # Zalo Mini App cho nhân viên, quản lý, chủ chuỗi (TypeScript, React)
├─ ai-service/         # Python, FastAPI: gợi ý món, chatbot NLP
├─ docs/               # Đặc tả, thiết kế, mô tả API
├─ docker-compose.yml  # PostgreSQL + Redis cho môi trường phát triển
├─ .env.example        # Mẫu biến môi trường
└─ README.md
```

## Công nghệ

| Phần | Công nghệ |
|---|---|
| Backend | Java, Spring Boot |
| Mini App | TypeScript, React, Zalo Mini App SDK |
| Dịch vụ AI | Python, FastAPI, PyTorch, Hugging Face Transformers |
| Cơ sở dữ liệu | PostgreSQL |
| Cache, thông báo thời gian thực | Redis |
| Thanh toán, đăng nhập | Zalo Checkout SDK, Zalo Open API |
| Triển khai | Docker, Docker Compose |

## Yêu cầu cài đặt

- [Docker Desktop](https://www.docker.com/products/docker-desktop/) (có Docker Compose)
- JDK (phiên bản theo cấu hình của `backend`)
- Node.js (phiên bản theo cấu hình của các Mini App)
- Python 3.10 trở lên (cho `ai-service`)

## Chạy môi trường phát triển

### 1. Tạo file cấu hình

PowerShell (Windows):

```powershell
Copy-Item .env.example .env
```

Bash (macOS/Linux):

```bash
cp .env.example .env
```

Mở `.env` và đổi mật khẩu nếu cần. Nếu bỏ qua bước này, `docker-compose.yml` vẫn chạy được với giá trị mặc định.

### 2. Khởi động PostgreSQL và Redis

```bash
docker compose up -d
docker compose ps
```

Khi cột trạng thái hiển thị `healthy` cho cả hai dịch vụ là đã sẵn sàng.

| Dịch vụ | Địa chỉ | Thông tin mặc định |
|---|---|---|
| PostgreSQL | `localhost:5432` | database `coffee_chain`, user `coffee`, mật khẩu `coffee_dev_password` |
| Redis | `localhost:6379` | mật khẩu `redis_dev_password` |

Các giá trị này lấy từ `.env`. Chỉ dùng cho môi trường phát triển.

### 3. Kiểm tra kết nối

```bash
docker compose exec postgres psql -U coffee -d coffee_chain -c "select 1;"
docker compose exec redis redis-cli -a redis_dev_password ping
```

Kết quả mong đợi: `1` và `PONG`.

### 4. Dừng và dọn dẹp

```bash
docker compose down        # dừng, giữ dữ liệu
docker compose down -v     # dừng và xóa toàn bộ dữ liệu
```

### 5. Chạy từng phần của dự án

Phần này sẽ bổ sung khi các thành phần được dựng xong:

- [ ] `backend`: cách build và chạy
- [ ] `miniapp-customer`: cách chạy và xem thử trong Zalo
- [ ] `miniapp-staff`: cách chạy và xem thử trong Zalo
- [ ] `ai-service`: cách cài môi trường, huấn luyện và chạy

## Tài liệu

Đặt trong thư mục `docs/`:

- Mô tả bài toán (bản rút gọn)
- Đặc tả và thiết kế hệ thống (bản chi tiết)

## Quy ước làm việc với Git

- Nhánh chính `main` luôn ở trạng thái chạy được.
- Việc nhỏ commit thẳng lên `main`; việc lớn dùng nhánh ngắn `feature/<tên-ngắn>` rồi gộp về `main` và xóa nhánh.
- Thông điệp commit theo dạng `loại(phạm vi): nội dung`, ví dụ `feat(order): tạo đơn từ giỏ hàng`.
  - Loại thường dùng: `feat`, `fix`, `docs`, `refactor`, `test`, `chore`.
- Gắn tag tại các mốc hoàn thành (`v0.1`, `v0.2`...).
- **Không commit** `.env`, khóa bí mật Zalo/Checkout, mô hình huấn luyện nặng.

## Lộ trình

1. [x] Dựng cấu trúc dự án, Docker Compose, README
2. [ ] Backend: khung dự án, kết nối PostgreSQL và Redis, đăng nhập Zalo, phân quyền
3. [ ] Thực đơn và chi nhánh
4. [ ] Đặt hàng, thanh toán Checkout SDK, khuyến mãi
5. [ ] Mini App khách hàng
6. [ ] Mini App quản trị, thống kê
7. [ ] Tích điểm và hạng thành viên
8. [ ] Dịch vụ AI: gợi ý món, chatbot đặt hàng và hỗ trợ khách
9. [ ] Kiểm thử, hoàn thiện, báo cáo