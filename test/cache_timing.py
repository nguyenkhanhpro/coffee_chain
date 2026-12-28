#!/usr/bin/env python3
"""
Đo hiệu quả cache Redis: so sánh lần gọi ĐẦU (chưa có cache) với lần gọi LẶP LẠI (đã có cache).
Chỉ dùng thư viện chuẩn Python 3.8+.

    python cache_timing.py --branch 1 --out ket-qua-cache.txt
    python cache_timing.py --branch 1 --users 20 --pmin 1 --pmax 40

Điều kiện:
  - Backend chạy với DB đã có dữ liệu (ví dụ coffee_bench sau seed_benchmark.sql).
  - app.zalo.mock-enabled: true, app.rate-limit.auth-limit đủ lớn (>= 50).
  - app.cache.enabled: true và app.cache.stats-ttl-seconds > 0 (mặc định đã bật).
  - --branch: mã chi nhánh có thật. --pmin/--pmax: khoảng mã món có thật (seed mặc định: 1..40).
  - --users: số khách đo for-you; khách seed có zaloId zb<g>, số điện thoại 08 + 8 chữ số (g = 1..3000).
"""
import argparse, json, random, statistics, sys, time, urllib.error, urllib.request
from datetime import date, timedelta

if hasattr(sys.stdout, "reconfigure"):
    sys.stdout.reconfigure(encoding="utf-8")

ap = argparse.ArgumentParser()
ap.add_argument("--base", default="http://localhost:8080")
ap.add_argument("--branch", type=int, required=True)
ap.add_argument("--users", type=int, default=20)
ap.add_argument("--pmin", type=int, default=1)
ap.add_argument("--pmax", type=int, default=40)
ap.add_argument("--owner-phone", default="0900000001")
ap.add_argument("--out", default="ket-qua-cache.txt")
A = ap.parse_args()
BASE = A.base.rstrip("/")


class Tee:
    def __init__(self, path):
        self.c = sys.stdout
        self.f = open(path, "w", encoding="utf-8-sig") if path else None

    def write(self, t):
        self.c.write(t)
        if self.f:
            self.f.write(t)

    def flush(self):
        self.c.flush()
        if self.f:
            self.f.flush()


sys.stdout = Tee(A.out)


def call(method, path, token=None, body=None):
    headers = {}
    data = None
    if body is not None:
        data = json.dumps(body).encode("utf-8")
        headers["Content-Type"] = "application/json"
    if token:
        headers["Authorization"] = "Bearer " + token
    req = urllib.request.Request(BASE + path, data=data, method=method, headers=headers)
    t0 = time.perf_counter()
    try:
        with urllib.request.urlopen(req, timeout=120) as r:
            code, raw = r.status, r.read()
    except urllib.error.HTTPError as e:
        code, raw = e.code, e.read()
    ms = (time.perf_counter() - t0) * 1000
    try:
        js = json.loads(raw.decode("utf-8") or "null")
    except ValueError:
        js = None
    return code, js, ms


def login(zid, name, phone):
    code, js, _ = call("POST", "/api/auth/zalo-login", body={"accessToken": f"mock:{zid}:{name}:{phone}", "phoneCode": "mock"})
    if code != 200:
        print(f"Không đăng nhập được ({zid}): HTTP {code} {js}")
        sys.exit(2)
    return js["data"]["accessToken"]


def measure(label, calls):
    """calls: danh sách (method, path, token). Gọi lượt 1 (chưa cache) rồi lượt 2 (đã cache)."""
    cold, warm, bad, first_err = [], [], 0, None
    for m, p, t in calls:
        c, js, ms = call(m, p, t)
        if c != 200:
            bad += 1
            first_err = first_err or (c, p, (js or {}).get("message") if isinstance(js, dict) else js)
        cold.append(ms)
    for m, p, t in calls:
        c, js, ms = call(m, p, t)
        bad += c != 200
        warm.append(ms)
    mc, mw = statistics.median(cold), statistics.median(warm)
    print(f"{label:<44} {len(calls):>3} lần | lần đầu {mc:8.1f} ms | đã cache {mw:7.1f} ms | nhanh gấp {mc / mw:6.1f}x"
          + (f"   (!) {bad} lời gọi không trả 200" if bad else ""))
    if first_err:
        print(f"   Lỗi đầu tiên: HTTP {first_err[0]} tại {first_err[1]}\n   Thông báo: {first_err[2]}")
    return mc, mw, bad


print(f"Máy chủ: {BASE}  chi nhánh={A.branch}")
code, _, _ = call("GET", f"/api/branches/{A.branch}/menu")
if code != 200:
    print(f"DỪNG: chi nhánh {A.branch} không có trong DB mà backend đang dùng (HTTP {code}).")
    print("Hãy trỏ backend vào DB đo (biến môi trường POSTGRES_DB=coffee_bench rồi khởi động lại) hoặc dùng --branch có thật.")
    print("Script chưa tạo tài khoản nào.")
    sys.exit(2)
def login_owner():
    # DB thật dùng zaloId "zowner"; DB đo (seed_benchmark.sql) dùng "zowner-bench"
    for zid in ("zowner", "zowner-bench"):
        c, js, _ = call("POST", "/api/auth/zalo-login", body={"accessToken": f"mock:{zid}:Chu Chuoi:{A.owner_phone}", "phoneCode": "mock"})
        if c == 200:
            return js["data"]["accessToken"]
    print(f"Không đăng nhập được owner (HTTP {c}): {js}")
    sys.exit(2)


owner = login_owner()
today = date.today()

# 1. Top món bán chạy: mỗi lời gọi dùng "từ ngày" khác nhau để mỗi khoá cache là mới
offsets = random.sample(range(200, 366), 10)
top = [("GET", f"/api/admin/stats/top-products?from={today - timedelta(days=o)}&to={today}&branchId={A.branch}&limit=10&sortBy=QUANTITY", owner)
       for o in offsets]

# 2. Thường mua cùng: mỗi lời gọi một cặp món khác nhau
pairs = set()
while len(pairs) < 20:
    a, b = sorted(random.sample(range(A.pmin, A.pmax + 1), 2))
    pairs.add((a, b))
# 3. Dành cho bạn: mỗi lời gọi một khách khác nhau (đăng nhập trước để lấy token)
gs = random.sample(range(1, 3001), A.users)
fy = []
for g in gs:
    tok = login(f"zb{g}", f"Khach Bench {g}", "08" + str(g).zfill(8))
    fy.append(("GET", f"/api/recommendations/for-you?branchId={A.branch}&limit=10", tok))
first_tok = fy[0][2]
tog = [("GET", f"/api/recommendations/together?productIds={a},{b}&branchId={A.branch}&limit=5", first_tok) for a, b in sorted(pairs)]

print("\nKết quả (trung vị): lần đầu = tính từ CSDL, đã cache = đọc từ Redis\n")
rows = [measure("Top món bán chạy (365 ngày)", top),
        measure("Thường mua cùng (cặp món)", tog),
        measure("Dành cho bạn (mỗi lần một khách)", fy)]
print("\nLưu ý: các lời gọi 'lần đầu' dùng khoá chưa từng gọi; nếu chạy lại script trong vòng TTL, một số khoá có thể đã có sẵn.")
sys.exit(1 if any(r[2] for r in rows) else 0)