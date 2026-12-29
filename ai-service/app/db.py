"""Đọc RFM từ Postgres và ghi kết quả vào segment_runs / customer_segments."""
import pandas as pd
import psycopg

from . import config
from .rfm import SegmentResult

# Cùng định nghĩa R/F/M với SegmentRepository.insertSegments bên Java.
RFM_SQL = """
SELECT o.user_id,
       (EXTRACT(EPOCH FROM (now() - MAX(o.completed_at))) / 86400)::int AS recency,
       COUNT(*)::int AS frequency,
       SUM(o.subtotal)::bigint AS monetary
FROM orders o
JOIN users u ON u.id = o.user_id AND u.active
JOIN roles r ON r.id = u.role_id AND r.name = 'CUSTOMER'
WHERE o.status = 'COMPLETED'
GROUP BY o.user_id
"""


def load_rfm(conn: psycopg.Connection) -> pd.DataFrame:
    with conn.cursor() as cur:
        cur.execute(RFM_SQL)
        rows = cur.fetchall()
    return pd.DataFrame(rows, columns=["user_id", "recency", "frequency", "monetary"]).astype(
        {"user_id": "int64", "recency": "int64", "frequency": "int64", "monetary": "int64"})


def save(conn: psycopg.Connection, res: SegmentResult) -> int:
    """Ghi một lần chạy mới. Backend luôn lấy lần chạy mới nhất nên không cần xoá lần cũ."""
    with conn.transaction(), conn.cursor() as cur:
        cur.execute("SELECT id, name FROM segment_groups")
        gid = {name: i for i, name in cur.fetchall()}
        missing = set(res.profile.index) - set(gid)
        if missing:
            raise RuntimeError(f"segment_groups thiếu nhóm: {sorted(missing)}")
        cur.execute(
            "INSERT INTO segment_runs (n_clusters, silhouette, davies_bouldin) VALUES (%s, %s, %s) RETURNING id",
            (res.k, round(res.silhouette, 4), round(res.davies_bouldin, 4)))
        run_id = cur.fetchone()[0]
        cur.executemany(
            "INSERT INTO customer_segments (user_id, segment_group_id, run_id, recency, frequency, monetary) "
            "VALUES (%s, %s, %s, %s, %s, %s)",
            [(int(r.user_id), gid[r.group], run_id, int(r.recency), int(r.frequency), int(r.monetary))
             for r in res.labels.itertuples()])
    return run_id


def connect(dbname: str | None = None) -> psycopg.Connection:
    p = config.db_params(dbname)
    print(f"Kết nối {p['user']}@{p['host']}:{p['port']}/{p['dbname']}")
    return psycopg.connect(**p)
