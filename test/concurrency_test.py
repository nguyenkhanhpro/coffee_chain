#!/usr/bin/env python3
"""
Kiểm thử đồng thời (concurrency) cho Coffee Chain backend. Chỉ dùng thư viện chuẩn Python 3.8+.

Cách chạy (Windows PowerShell):
    python concurrency_test.py
    python concurrency_test.py --out ket-qua-dong-thoi.txt
Điều kiện:
  - app.zalo.mock-enabled: true (đăng nhập mock + API dev simulate-payment)
  - app.rate-limit.auth-limit >= 50 (script đăng nhập khoảng 15 tài khoản trong vài giây)
  - Chi nhánh/sản phẩm do script tự tạo nên không đụng dữ liệu cũ.
Mỗi tình huống bắn N request cùng lúc (Barrier) rồi kiểm tra bất biến của dữ liệu.
Mã thoát 0 nếu mọi kiểm tra đạt, 1 nếu có kiểm tra thất bại.
"""
import argparse, json, random, sys, threading, time, urllib.error, urllib.request, uuid
from datetime import datetime, timedelta, timezone

if hasattr(sys.stdout, "reconfigure"):
    sys.stdout.reconfigure(encoding="utf-8")

ap = argparse.ArgumentParser()
ap.add_argument("--base", default="http://localhost:8080")
ap.add_argument("--owner-phone", default="0900000001")
ap.add_argument("--out", default="ket-qua-dong-thoi.txt", help="file kết quả (UTF-8); để trống để không ghi file")
ARGS = ap.parse_args()


class Tee:
    """Vừa in ra màn hình vừa ghi file UTF-8 (có BOM để Notepad nhận đúng)."""
    def __init__(self, path):
        self.console = sys.stdout
        self.file = open(path, "w", encoding="utf-8-sig") if path else None

    def write(self, text):
        self.console.write(text)
        if self.file:
            self.file.write(text)

    def flush(self):
        self.console.flush()
        if self.file:
            self.file.flush()


sys.stdout = Tee(ARGS.out)
BASE = ARGS.base.rstrip("/")
RUN = str(int(time.time() * 1000))
PRICE = 20000

# ---------------------------------------------------------------- HTTP
def call(method, path, token=None, body=None, form=None):
    headers, data = {}, None
    if form is not None:
        boundary = "----cc" + uuid.uuid4().hex
        chunks = [f'--{boundary}\r\nContent-Disposition: form-data; name="{k}"\r\n\r\n{v}\r\n' for k, v in form]
        chunks.append(f"--{boundary}--\r\n")
        data = "".join(chunks).encode("utf-8")
        headers["Content-Type"] = f"multipart/form-data; boundary={boundary}"
    elif body is not None:
        data = json.dumps(body).encode("utf-8")
        headers["Content-Type"] = "application/json"
    if token:
        headers["Authorization"] = "Bearer " + token
    req = urllib.request.Request(BASE + path, data=data, method=method, headers=headers)
    try:
        with urllib.request.urlopen(req, timeout=60) as r:
            code, raw = r.status, r.read()
    except urllib.error.HTTPError as e:
        code, raw = e.code, e.read()
    except Exception as e:  # mất kết nối...
        return 0, {"message": str(e)}
    try:
        js = json.loads(raw.decode("utf-8") or "null")
    except ValueError:
        js = None
    return code, js


def race(n, fn):
    """Chạy fn(i) trên n luồng, tất cả xuất phát cùng lúc."""
    out, barrier = [None] * n, threading.Barrier(n)

    def worker(i):
        barrier.wait()
        out[i] = fn(i)

    ts = [threading.Thread(target=worker, args=(i,)) for i in range(n)]
    [t.start() for t in ts]
    [t.join() for t in ts]
    return out


def ok(code):
    return code in (200, 201)


def data(js, *keys, default=None):
    cur = js
    for k in keys:
        if not isinstance(cur, dict) or k not in cur:
            return default
        cur = cur[k]
    return cur


# ---------------------------------------------------------------- báo cáo
RESULTS = []


def check(name, cond, detail=""):
    RESULTS.append(cond)
    print(f"   [{'ĐẠT ' if cond else 'LỖI '}] {name}" + (f"  ->  {detail}" if detail else ""))


def summary_codes(rs):
    d = {}
    for c, _ in rs:
        d[c] = d.get(c, 0) + 1
    return dict(sorted(d.items()))


def section(t):
    print("\n" + "=" * 78 + f"\n{t}\n" + "=" * 78)


def must(code_js, what):
    code, js = code_js
    if not ok(code):
        print(f"\nKhông chuẩn bị được dữ liệu ({what}): HTTP {code} {js}")
        print("Dừng test. Kiểm tra: app đang chạy, mock-enabled=true, auth-limit đủ lớn.")
        sys.exit(2)
    return js


# ---------------------------------------------------------------- chuẩn bị
def login(zid, name, phone):
    js = must(call("POST", "/api/auth/zalo-login",
                   body={"accessToken": f"mock:{zid}:{name}:{phone}", "phoneCode": "mock"}), f"đăng nhập {name}")
    return js["data"]["accessToken"], js["data"]["user"]["id"]


def rand_phone():
    return "09" + str(random.randint(10000000, 99999999))


def iso(delta_days):
    return (datetime.now(timezone.utc) + timedelta(days=delta_days)).strftime("%Y-%m-%dT%H:%M:%SZ")


def customer(tag):
    return login(f"zc{tag}{RUN}", f"KH {tag}", rand_phone())


def new_voucher(owner, code, max_uses, value=5000):
    return must(call("POST", "/api/vouchers", owner, body={
        "code": code, "discountType": "FIXED", "discountValue": value, "maxUses": max_uses,
        "startAt": iso(-1), "endAt": iso(30)}), "tạo voucher")["data"]["id"]


print(f"Máy chủ: {BASE}   Mã lượt chạy: {RUN}")
section("0. Chuẩn bị dữ liệu")
owner, _ = login("zowner", "Chu Chuoi", ARGS.owner_phone)
branch = must(call("POST", "/api/branches", owner, form=[("name", f"CN Dong thoi {RUN}"), ("address", "1 Pho Rec, Ha Noi")]),
              "tạo chi nhánh")["data"]["id"]
cat = must(call("POST", "/api/categories", owner, body={"name": f"Cat DT {RUN}"}), "tạo danh mục")["data"]["id"]
prod = must(call("POST", "/api/products", owner, form=[("categoryId", cat), ("name", f"SP DT {RUN}"),
                                                     ("description", "Test dong thoi"), ("basePrice", PRICE)]),
            "tạo sản phẩm")["data"]["id"]
print(f"   chi nhánh={branch}  danh mục={cat}  sản phẩm={prod} ({PRICE}đ)")


def place(token, voucher_uv=None, use_wallet=False):
    body = {"branchId": branch, "fulfillmentType": "PICKUP", "items": [{"productId": prod, "quantity": 1}]}
    if voucher_uv:
        body["userVoucherId"] = voucher_uv
    if use_wallet:
        body["useWallet"] = True
    return call("POST", "/api/me/orders", token, body=body)


# ---------------------------------------------------------------- T1
section("T1. Phát voucher còn 3 lượt cho 8 khách cùng lúc (khóa tồn kho voucher)")
vid = new_voucher(owner, f"CCSTK{RUN}", 3)
users = [customer(f"s{i}") for i in range(8)]
rs = race(8, lambda i: call("POST", f"/api/vouchers/{vid}/issue", owner, body={"userIds": [users[i][1]]}))
print("   mã trả về:", summary_codes(rs))
check("Không có lỗi 5xx / mất kết nối", all(c < 500 and c != 0 for c, _ in rs), str(summary_codes(rs)))
check("Đúng 3 yêu cầu thành công", sum(ok(c) for c, _ in rs) == 3)
check("5 yêu cầu còn lại bị từ chối 409 (hết lượt)", sum(c == 409 for c, _ in rs) == 5)
_, v = call("GET", f"/api/vouchers/{vid}", owner)
check("usedCount của voucher = 3 (không phát vượt)", data(v, "data", "usedCount") == 3, f"usedCount={data(v, 'data', 'usedCount')}")

# ---------------------------------------------------------------- T2
section("T2. Một voucher của khách dùng cho 6 đơn đặt cùng lúc")
cust_tok, cust_id = customer("v")
vid2 = new_voucher(owner, f"CCUSE{RUN}", 5)
must(call("POST", f"/api/vouchers/{vid2}/issue", owner, body={"userIds": [cust_id]}), "phát voucher")
_, lst = call("POST", "/api/me/vouchers/search?page=0&size=50", cust_tok, body={})
uv = next((x["id"] for x in data(lst, "data", "content", default=[]) if data(x, "voucher", "id") == vid2), None)
if uv is None:
    print("   Không lấy được id voucher của khách, dừng T2"); check("Lấy được voucher của khách", False)
else:
    rs = race(6, lambda i: place(cust_tok, uv))
    print("   mã trả về:", summary_codes(rs))
    check("Không có lỗi 5xx / mất kết nối", all(c < 500 and c != 0 for c, _ in rs), str(summary_codes(rs)))
    check("Đúng 1 đơn dùng được voucher", sum(ok(c) for c, _ in rs) == 1,
          f"{sum(ok(c) for c, _ in rs)} đơn thành công -> voucher bị dùng nhiều lần" if sum(ok(c) for c, _ in rs) != 1 else "")
    _, d = call("GET", f"/api/me/vouchers/{uv}", cust_tok)
    check("Trạng thái voucher cuối cùng = USED", data(d, "data", "status") == "USED", f"status={data(d, 'data', 'status')}")

# ---------------------------------------------------------------- T3
section("T3. Callback thanh toán gửi lặp 5 lần cùng lúc (cùng transId)")
pay_tok, pay_id = customer("p")
code, js = place(pay_tok)
oid = data(js, "data", "id")
check("Tạo đơn chờ thanh toán", ok(code) and oid is not None, f"HTTP {code}")
if oid:
    trans = f"TCC{RUN}"
    rs = race(5, lambda i: call("POST", f"/api/dev/orders/{oid}/simulate-payment", owner,
                                body={"success": True, "transId": trans}))
    print("   mã trả về:", summary_codes(rs))
    check("Không có lỗi 5xx / mất kết nối", all(c < 500 and c != 0 for c, _ in rs), str(summary_codes(rs)))
    check("Ít nhất 1 yêu cầu ghi nhận thanh toán", any(ok(c) for c, _ in rs))
    _, o = call("GET", f"/api/me/orders/{oid}", pay_tok)
    check("Đơn kết thúc ở trạng thái PLACED", data(o, "data", "status") == "PLACED", f"status={data(o, 'data', 'status')}")

    # ---------------------------------------------------------------- T4
    section("T4. Hủy cùng một đơn đã thanh toán 5 lần cùng lúc (hoàn ví đúng 1 lần)")
    _, w0 = call("GET", "/api/me/wallet", pay_tok)
    before = data(w0, "data", "balance", default=0)
    rs = race(5, lambda i: call("POST", f"/api/me/orders/{oid}/cancel", pay_tok))
    print("   mã trả về:", summary_codes(rs))
    check("Không có lỗi 5xx / mất kết nối", all(c < 500 and c != 0 for c, _ in rs), str(summary_codes(rs)))
    check("Đúng 1 yêu cầu hủy thành công", sum(ok(c) for c, _ in rs) == 1, f"{sum(ok(c) for c, _ in rs)} thành công")
    _, w1 = call("GET", "/api/me/wallet", pay_tok)
    after = data(w1, "data", "balance", default=0)
    check(f"Ví tăng đúng {PRICE}đ (hoàn 1 lần)", after - before == PRICE, f"trước={before}, sau={after}, chênh={after - before}")
    _, o = call("GET", f"/api/me/orders/{oid}", pay_tok)
    check("Đơn kết thúc ở trạng thái CANCELLED", data(o, "data", "status") == "CANCELLED", f"status={data(o, 'data', 'status')}")

    # ---------------------------------------------------------------- T5
    section(f"T5. Ví có {after}đ, đặt 4 đơn {PRICE}đ cùng lúc (không được trừ ví âm / trừ quá)")
    rs = race(4, lambda i: place(pay_tok, use_wallet=True))
    print("   mã trả về:", summary_codes(rs))
    check("Không có lỗi 5xx / mất kết nối", all(c < 500 and c != 0 for c, _ in rs), str(summary_codes(rs)))
    good = [js for c, js in rs if ok(c)]
    used = [data(js, "data", "walletUsed") for js in good]
    _, w2 = call("GET", "/api/me/wallet", pay_tok)
    final = data(w2, "data", "balance", default=-1)
    check("Số dư ví không âm", final >= 0, f"số dư cuối={final}")
    if all(u is not None for u in used):
        total = sum(used)
        check("Có ít nhất 1 đơn thực sự dùng ví (tránh đạt giả)", total > 0, f"tổng dùng={total}")
        check("Tổng tiền ví đã dùng <= số dư ban đầu", total <= after, f"tổng dùng={total}, ban đầu={after}")
        check("Số dư cuối = số dư đầu - tổng đã dùng (không mất/thừa tiền)", final == after - total,
              f"đầu={after}, dùng={total}, cuối={final}")
    else:
        print("   (!) Phản hồi đặt đơn không có trường data.walletUsed, bỏ qua 2 kiểm tra đối chiếu."
              " Chỉ kiểm tra số dư không âm.")

section("KẾT QUẢ")
bad = RESULTS.count(False)
print(f"   Đạt {RESULTS.count(True)}/{len(RESULTS)} kiểm tra, lỗi {bad}.")
sys.exit(1 if bad else 0)