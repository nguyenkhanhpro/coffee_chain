"""Sinh dữ liệu RFM mô phỏng theo 5 kiểu khách, có nhãn thật để đánh giá thuật toán."""
import numpy as np
import pandas as pd

from .rfm import CHURN, HIGH, LAPSING, LOYAL, NEW

# (nhãn, tỉ lệ, R từ-đến, F từ-đến, tiền mỗi đơn từ-đến)
ARCHETYPES = [
    (NEW,    0.30, (1, 29),   (1, 2),   (30_000, 80_000)),
    (LOYAL,  0.30, (1, 25),   (3, 10),  (35_000, 70_000)),
    (HIGH,   0.10, (1, 20),   (8, 30),  (90_000, 160_000)),
    (LAPSING, 0.15, (31, 89), (2, 15),  (35_000, 90_000)),
    (CHURN,  0.15, (91, 365), (1, 10),  (30_000, 90_000)),
]


def generate(n: int = 2000, seed: int = 1) -> pd.DataFrame:
    rng = np.random.default_rng(seed)
    rows = []
    uid = 1
    for label, share, (r0, r1), (f0, f1), (a0, a1) in ARCHETYPES:
        for _ in range(int(n * share)):
            f = int(rng.integers(f0, f1 + 1))
            r = int(rng.integers(r0, r1 + 1))
            m = int(round(f * rng.uniform(a0, a1), -3))
            rows.append((uid, r, f, m, label))
            uid += 1
    return pd.DataFrame(rows, columns=["user_id", "recency", "frequency", "monetary", "true_group"])
