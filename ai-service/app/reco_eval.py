"""Đánh giá offline gợi ý "Dành cho bạn" và "Thường mua cùng" so với baseline món bán chạy.

Thuật toán lai được cài lại đúng như RecommendationServiceImpl / RecommendationRepository bên Java:
  for-you : điểm = 0.6 * CF/maxCF + 0.4 * số_lần_mua/maxMua ; CF = cosine trên tập món, 50 khách giống nhất.
  together: sum(cooc / sqrt(n_p * n_q)) trên các đơn hoàn tất.
Cách chia: đơn hoàn tất CUỐI của mỗi khách (khách có >= 2 đơn) là đề kiểm tra; mọi đơn còn lại là dữ liệu học.
Đơn kiểm tra của MỌI khách bị loại khỏi dữ liệu học nên không rò rỉ thông tin.
"""
from __future__ import annotations

import numpy as np
import pandas as pd
import psycopg
from scipy import sparse

CF_W, PERSONAL_W, SIMILAR_USERS = 0.6, 0.4, 50

ITEMS_SQL = """
SELECT o.id AS order_id, o.user_id, o.completed_at, oi.product_id, SUM(oi.quantity)::int AS qty
FROM orders o
JOIN order_items oi ON oi.order_id = o.id
JOIN users u ON u.id = o.user_id AND u.active
JOIN roles r ON r.id = u.role_id AND r.name = 'CUSTOMER'
WHERE o.status = 'COMPLETED'
GROUP BY o.id, o.user_id, o.completed_at, oi.product_id
"""


def load_items(conn: psycopg.Connection) -> pd.DataFrame:
    with conn.cursor() as cur:
        cur.execute(ITEMS_SQL)
        rows = cur.fetchall()
    return pd.DataFrame(rows, columns=["order_id", "user_id", "completed_at", "product_id", "qty"])


def split(items: pd.DataFrame):
    """Trả về (train, test); test = đơn cuối của khách có >= 2 đơn."""
    o = items.drop_duplicates("order_id")[["order_id", "user_id", "completed_at"]]
    o = o.sort_values(["user_id", "completed_at", "order_id"])
    n = o.groupby("user_id")["order_id"].transform("count")
    last = o.groupby("user_id")["order_id"].transform("last")
    test_ids = set(o.loc[(n >= 2) & (o["order_id"] == last), "order_id"])
    mask = items["order_id"].isin(test_ids)
    return items[~mask], items[mask]


# ---------- chỉ số ----------
def _metrics(ranked: list[int], relevant: set[int], k: int) -> tuple[float, float, float, float]:
    top = ranked[:k]
    hits = [1.0 if p in relevant else 0.0 for p in top]
    h = sum(hits)
    dcg = sum(x / np.log2(i + 2) for i, x in enumerate(hits))
    idcg = sum(1 / np.log2(i + 2) for i in range(min(len(relevant), k)))
    return float(h > 0), h / k, h / len(relevant), (dcg / idcg if idcg else 0.0)  # hit, precision, recall, ndcg


class Model:
    def __init__(self, train: pd.DataFrame):
        self.products = np.array(sorted(train["product_id"].unique()))
        self.pidx = {p: i for i, p in enumerate(self.products)}
        users = np.array(sorted(train["user_id"].unique()))
        self.uidx = {u: i for i, u in enumerate(users)}
        self.users = users
        # số đơn mỗi khách mua từng món (tương đương personalCounts)
        d = train.drop_duplicates(["order_id", "product_id"])
        r = d["user_id"].map(self.uidx).to_numpy()
        c = d["product_id"].map(self.pidx).to_numpy()
        self.counts = sparse.csr_matrix((np.ones(len(d)), (r, c)), shape=(len(users), len(self.products)))
        self.binary = self.counts.copy()
        self.binary.data[:] = 1.0
        self.n_u = np.asarray(self.binary.sum(axis=1)).ravel()
        # bán chạy: tổng số lượng (Java lọc 90 ngày và khung giờ, ở đây dùng toàn bộ dữ liệu học)
        q = train.groupby("product_id")["qty"].sum()
        self.bestsellers = [int(p) for p in sorted(q.index, key=lambda p: (-q[p], p))]
        # đồng xuất hiện
        oi = d["order_id"].astype("category")
        m = sparse.csr_matrix((np.ones(len(d)), (oi.cat.codes.to_numpy(), c)),
                              shape=(len(oi.cat.categories), len(self.products)))
        self.cooc = (m.T @ m).toarray()
        self.freq = np.diag(self.cooc).copy()
        np.fill_diagonal(self.cooc, 0)

    # --- for-you ---
    def _personal(self, ui):
        row = self.counts[ui].toarray().ravel()
        return row

    def _cf(self, ui):
        me = self.binary[ui].toarray().ravel()
        n_me = me.sum()
        common = self.binary @ me
        sim = np.zeros(len(self.users))
        ok = (common > 0) & (np.arange(len(self.users)) != ui)
        sim[ok] = common[ok] / np.sqrt(self.n_u[ok] * n_me)
        order = np.lexsort((self.users, -sim))[:SIMILAR_USERS]   # sim giảm, hòa thì user_id nhỏ
        order = order[sim[order] > 0]
        return np.asarray(self.binary[order].T @ sim[order]).ravel()

    def _rank(self, score: np.ndarray, k: int, exclude=()) -> list[int]:
        idx = np.lexsort((self.products, -score))
        out = [int(self.products[i]) for i in idx if score[i] > 0 and int(self.products[i]) not in exclude]
        return self._pad(out, k, exclude)

    def _pad(self, out: list[int], k: int, exclude=()):
        for p in self.bestsellers:
            if len(out) >= k:
                break
            if p not in out and p not in exclude:
                out.append(p)
        return out

    def for_you(self, user_id: int, k: int, mode: str) -> list[int]:
        ui = self.uidx.get(user_id)
        if mode == "bestseller" or ui is None:
            return self._pad([], k)
        mine = self._personal(ui)
        cf = self._cf(ui)
        pers = mine / mine.max() if mine.max() > 0 else mine
        cfn = cf / cf.max() if cf.max() > 0 else cf
        score = {"personal": pers, "cf": cfn, "hybrid": CF_W * cfn + PERSONAL_W * pers}[mode]
        return self._rank(score, k)

    def together(self, seed: int, k: int, mode: str) -> list[int]:
        si = self.pidx.get(seed)
        if mode == "bestseller" or si is None:
            return self._pad([], k, {seed})
        with np.errstate(divide="ignore", invalid="ignore"):
            score = np.where(self.freq > 0, self.cooc[si] / np.sqrt(self.freq[si] * self.freq), 0.0)
        return self._rank(score, k, {seed})


def evaluate(items: pd.DataFrame, ks=(5, 10), seed=7, n_boot=1000) -> dict:
    train, test = split(items)
    model = Model(train)
    rng = np.random.default_rng(seed)
    out: dict = {"n_train_orders": train["order_id"].nunique(), "n_test_orders": test["order_id"].nunique()}

    # ---- for-you ----
    per_user = []
    for oid, g in test.groupby("order_id"):
        uid = int(g["user_id"].iloc[0])
        rel = set(int(p) for p in g["product_id"])
        per_user.append((uid, rel))
    rows = []
    for mode in ("bestseller", "personal", "cf", "hybrid"):
        for k in ks:
            ms = np.array([_metrics(model.for_you(u, k, mode), rel, k) for u, rel in per_user])
            rows.append({"mode": mode, "k": k, "hit": ms[:, 0].mean(), "precision": ms[:, 1].mean(),
                         "recall": ms[:, 2].mean(), "ndcg": ms[:, 3].mean(), "_hits": ms[:, 0]})
    out["for_you"] = rows
    out["n_users"] = len(per_user)
    k = max(ks)
    base = next(r for r in rows if r["mode"] == "bestseller" and r["k"] == k)["_hits"]
    hyb = next(r for r in rows if r["mode"] == "hybrid" and r["k"] == k)["_hits"]
    diffs = hyb - base
    boots = [diffs[rng.integers(0, len(diffs), len(diffs))].mean() for _ in range(n_boot)]
    out["for_you_gain"] = (float(diffs.mean()), float(np.percentile(boots, 2.5)), float(np.percentile(boots, 97.5)), k)

    # ---- together: mỗi món trong đơn kiểm tra làm "món trong giỏ", các món còn lại là đáp án ----
    cases = []
    for oid, g in test.groupby("order_id"):
        ps = sorted(set(int(p) for p in g["product_id"]))
        if len(ps) >= 2:
            cases += [(s, set(ps) - {s}) for s in ps]
    trows = []
    for mode in ("bestseller", "together"):
        for k in ks:
            ms = np.array([_metrics(model.together(s, k, mode), rel, k) for s, rel in cases]) if cases else np.zeros((1, 4))
            trows.append({"mode": mode, "k": k, "hit": ms[:, 0].mean(), "precision": ms[:, 1].mean(),
                          "recall": ms[:, 2].mean(), "ndcg": ms[:, 3].mean(), "_hits": ms[:, 0]})
    out["together"] = trows
    out["n_together_cases"] = len(cases)
    if cases:
        b = next(r for r in trows if r["mode"] == "bestseller" and r["k"] == k)["_hits"]
        t = next(r for r in trows if r["mode"] == "together" and r["k"] == k)["_hits"]
        d = t - b
        boots = [d[rng.integers(0, len(d), len(d))].mean() for _ in range(n_boot)]
        out["together_gain"] = (float(d.mean()), float(np.percentile(boots, 2.5)), float(np.percentile(boots, 97.5)), k)
    return out


def _table(rows):
    df = pd.DataFrame([{kk: v for kk, v in r.items() if not kk.startswith("_")} for r in rows])
    return df.round(4).to_string(index=False)


def report(res: dict) -> str:
    L = ["=== ĐÁNH GIÁ GỢI Ý (offline) ===",
         f"Đơn học: {res['n_train_orders']}   Đơn kiểm tra: {res['n_test_orders']} (đơn cuối của {res['n_users']} khách có >= 2 đơn)",
         "", "--- Dành cho bạn: đoán các món trong đơn kế tiếp của khách ---",
         "bestseller = baseline | personal = chỉ lịch sử cá nhân | cf = chỉ khách giống nhau | hybrid = thuật toán đang chạy (0.6 CF + 0.4 cá nhân)",
         _table(res["for_you"])]
    g, lo, hi, k = res["for_you_gain"]
    L.append(f"Hybrid hơn baseline về Hit@{k}: {g:+.3f}  (khoảng tin cậy 95%: {lo:+.3f} .. {hi:+.3f})")
    L += ["", f"--- Thường mua cùng: có {res['n_together_cases']} tình huống (một món làm 'giỏ', đoán các món còn lại cùng đơn) ---",
          _table(res["together"])]
    if "together_gain" in res:
        g, lo, hi, k = res["together_gain"]
        L.append(f"Together hơn baseline về Hit@{k}: {g:+.3f}  (khoảng tin cậy 95%: {lo:+.3f} .. {hi:+.3f})")
    L += ["", "Chỉ số: hit = có ít nhất một món đúng trong top-K; precision/recall/ndcg tính trên top-K.",
          "Giới hạn: dữ liệu mô phỏng; baseline bán chạy dùng toàn bộ dữ liệu học (Java dùng 90 ngày và khung giờ)."]
    return "\n".join(L)
