"""Phân khúc khách hàng bằng RFM + K-Means.

Quy trình: RFM thô -> sqrt(R), log1p(F,M) -> chuẩn hoá (z-score) -> K-Means (k=5)
-> gán tên nhóm cho từng cụm theo đặc trưng tâm cụm -> đo silhouette, Davies-Bouldin
-> đối chiếu với bản quy tắc RFM (cùng ngưỡng với backend Java).
"""
from __future__ import annotations

from dataclasses import dataclass, field

import numpy as np
import pandas as pd
from sklearn.cluster import KMeans
from sklearn.metrics import adjusted_rand_score, davies_bouldin_score, silhouette_score
from sklearn.preprocessing import StandardScaler

from . import config

NEW, LOYAL, HIGH, LAPSING, CHURN = (
    "Khách mới", "Khách trung thành", "Khách giá trị cao", "Khách sắp rời bỏ", "Khách đã rời bỏ")
GROUP_NAMES = [NEW, LOYAL, HIGH, LAPSING, CHURN]
COLS = ["recency", "frequency", "monetary"]


@dataclass
class SegmentResult:
    labels: pd.DataFrame                 # user_id, recency, frequency, monetary, cluster, group
    k: int
    silhouette: float
    davies_bouldin: float
    cluster_to_group: dict[int, str]
    profile: pd.DataFrame                # trung bình RFM + số khách theo nhóm
    k_scan: pd.DataFrame                 # silhouette/DB theo k = 2..8
    vs_rules: dict = field(default_factory=dict)


def rule_based(df: pd.DataFrame, lapse=config.LAPSE_DAYS, churn=config.CHURN_DAYS,
               pct=config.HIGH_VALUE_PERCENTILE) -> pd.Series:
    """Bản quy tắc, giống hệt SegmentRepository.insertSegments bên Java."""
    n = len(df)
    # PERCENT_RANK() của Postgres = (rank-1)/(n-1), rank kiểu 'min'
    m_rank = (df["monetary"].rank(method="min") - 1) / max(n - 1, 1)
    out = np.select(
        [df["recency"] > churn, df["recency"] > lapse, df["frequency"] <= 2,
         (df["frequency"] >= 3) & (m_rank >= pct)],
        [CHURN, LAPSING, NEW, HIGH], default=LOYAL)
    return pd.Series(out, index=df.index, name="rule_group")


def _features(df: pd.DataFrame) -> np.ndarray:
    # R: căn bậc hai (R trải rộng tới hàng trăm ngày, log làm tách cụm "rời bỏ" thành hai)
    # F, M: log1p vì lệch phải mạnh. Sau đó chuẩn hoá z-score để ba trục cùng trọng số.
    d = df[COLS].astype(float).to_numpy()
    x = np.column_stack([np.sqrt(d[:, 0]), np.log1p(d[:, 1]), np.log1p(d[:, 2])])
    return StandardScaler().fit_transform(x)


def name_clusters(centers: pd.DataFrame) -> dict[int, str]:
    """centers: index = id cụm, cột recency/frequency/monetary (trung bình thật, chưa chuẩn hoá).

    - R cao nhất  -> Khách đã rời bỏ; R cao thứ hai -> Khách sắp rời bỏ.
    - Trong 3 cụm còn lại: M cao nhất -> giá trị cao; F thấp hơn trong hai cụm cuối -> mới; còn lại -> trung thành.
    """
    if len(centers) != 5:
        raise ValueError("Cần đúng 5 cụm để khớp 5 nhóm trong segment_groups")
    by_r = centers.sort_values("recency", ascending=False)
    churn, lapsing = by_r.index[0], by_r.index[1]
    rest = centers.drop(index=[churn, lapsing])
    high = rest["monetary"].idxmax()
    rest2 = rest.drop(index=high)
    new = rest2["frequency"].idxmin()
    loyal = rest2.drop(index=new).index[0]
    return {int(churn): CHURN, int(lapsing): LAPSING, int(high): HIGH, int(new): NEW, int(loyal): LOYAL}


def scan_k(x: np.ndarray, ks=range(2, 9), seed=config.RANDOM_STATE) -> pd.DataFrame:
    rows = []
    sample = min(len(x), 10000)
    for k in ks:
        km = KMeans(n_clusters=k, n_init=10, random_state=seed).fit(x)
        rows.append({"k": k,
                     "silhouette": silhouette_score(x, km.labels_, sample_size=sample, random_state=seed),
                     "davies_bouldin": davies_bouldin_score(x, km.labels_),
                     "inertia": km.inertia_})
    return pd.DataFrame(rows)


def segment(df: pd.DataFrame, k: int = config.N_CLUSTERS, seed: int = config.RANDOM_STATE) -> SegmentResult:
    """df cần các cột user_id, recency, frequency, monetary."""
    if len(df) < max(10, k * 2):
        raise ValueError(f"Cần ít nhất {max(10, k * 2)} khách có đơn hoàn tất, hiện có {len(df)}")
    df = df.reset_index(drop=True).copy()
    x = _features(df)
    km = KMeans(n_clusters=k, n_init=20, random_state=seed).fit(x)
    df["cluster"] = km.labels_
    centers = df.groupby("cluster")[COLS].mean()
    mapping = name_clusters(centers)
    df["group"] = df["cluster"].map(mapping)

    sample = min(len(df), 10000)
    sil = float(silhouette_score(x, km.labels_, sample_size=sample, random_state=seed))
    dbi = float(davies_bouldin_score(x, km.labels_))

    rules = rule_based(df)
    vs_rules = {
        "agreement": float((rules == df["group"]).mean()),
        "adjusted_rand": float(adjusted_rand_score(rules, df["group"])),
        "confusion": pd.crosstab(rules.rename("quy_tac"), df["group"].rename("kmeans")),
    }
    profile = (df.groupby("group")
                 .agg(customers=("user_id", "count"), avg_recency=("recency", "mean"),
                      avg_frequency=("frequency", "mean"), avg_monetary=("monetary", "mean"))
                 .reindex(GROUP_NAMES).fillna(0).round(1))
    return SegmentResult(df, k, sil, dbi, mapping, profile, scan_k(x, seed=seed), vs_rules)


def report(res: SegmentResult) -> str:
    L = ["=== PHÂN KHÚC KHÁCH HÀNG: RFM + K-MEANS ===",
         f"Số khách: {len(res.labels)}   k = {res.k}",
         f"Silhouette = {res.silhouette:.4f}   Davies-Bouldin = {res.davies_bouldin:.4f}",
         "", "--- Chọn k (silhouette cao hơn, Davies-Bouldin thấp hơn là tốt hơn) ---",
         res.k_scan.round(4).to_string(index=False),
         "", "--- Hồ sơ từng nhóm ---", res.profile.to_string(),
         "", "--- Đối chiếu với quy tắc RFM ---",
         f"Trùng nhóm: {res.vs_rules['agreement']:.1%}   Adjusted Rand Index: {res.vs_rules['adjusted_rand']:.3f}",
         "(hàng = quy tắc, cột = K-Means)", res.vs_rules["confusion"].to_string()]
    return "\n".join(L)
