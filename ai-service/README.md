# ai-service — phân khúc khách hàng RFM + K-Means

Đọc đơn COMPLETED từ Postgres, tính R/F/M (cùng định nghĩa với backend Java), chạy K-Means (k=5),
gán tên 5 nhóm theo `segment_groups`, ghi `segment_runs` + `customer_segments`.
Backend luôn lấy lần chạy mới nhất nên không cần sửa Java để xem kết quả.

## Cài (Windows, PowerShell, trong thư mục ai-service)
    python -m venv .venv
    .\.venv\Scripts\Activate.ps1
    pip install -r requirements.txt

## 1) Chạy thử bằng dữ liệu mô phỏng (không cần DB)
    python -m pytest -q tests
    python run_segmentation.py --synthetic 2000 --out ket-qua-phan-khuc-mo-phong.txt

## 2) Chạy trên DB thật
Dùng DB `coffee_chain` (hoặc `coffee_bench` để có nhiều khách).
    $env:DATABASE_URL = "postgresql://coffee:<mat_khau>@localhost:5432/coffee_chain"
    python run_segmentation.py --db --dry-run --out ket-qua-phan-khuc-db.txt   # chỉ in báo cáo
    python run_segmentation.py --db                                            # ghi vào DB
Rồi gọi `GET /api/admin/segments` (Postman/Swagger) để thấy nhóm mới.

## 3) Chạy dạng service (để Java gọi)
    $env:AI_SERVICE_KEY = "doi-khoa-nay"       # tuỳ chọn
    uvicorn app.main:app --port 8000
    POST http://localhost:8000/segments/run    (header X-Internal-Key nếu có đặt khoá)

## Cách làm (để viết báo cáo)
- Đặc trưng: sqrt(R), log1p(F), log1p(M), rồi z-score. R dùng căn bậc hai vì log làm cụm "rời bỏ" bị tách đôi.
- k=5 cố định cho khớp 5 nhóm; báo cáo in thêm silhouette / Davies-Bouldin cho k=2..8 để chứng minh k hợp lý.
- Đặt tên cụm theo tâm cụm: R cao nhất = đã rời bỏ, cao nhì = sắp rời bỏ; trong 3 cụm còn lại
  M cao nhất = giá trị cao, F thấp hơn = mới, còn lại = trung thành.
- Đối chiếu với bản quy tắc (cùng ngưỡng 30/90 ngày, top 20% chi tiêu): in tỉ lệ trùng và Adjusted Rand Index.

## 4) Đánh giá gợi ý so với baseline (offline)
    python evaluate_reco.py --db --dbname coffee_bench --out ket-qua-goi-y.txt
Giữ đơn hoàn tất cuối của mỗi khách (có >= 2 đơn) làm đề kiểm tra, học trên phần còn lại, rồi so
bán chạy / chỉ cá nhân / chỉ CF / lai (thuật toán Java đang chạy) và "thường mua cùng" bằng Hit, Precision,
Recall, nDCG@5,10 kèm khoảng tin cậy 95% (bootstrap) cho phần chênh so với baseline.
