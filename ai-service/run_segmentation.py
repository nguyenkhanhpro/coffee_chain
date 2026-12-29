"""CLI.  Ví dụ:
  python run_segmentation.py --synthetic 2000          # dữ liệu mô phỏng, không cần DB
  python run_segmentation.py --db --dry-run            # đọc DB, chỉ in báo cáo
  python run_segmentation.py --db                      # đọc DB và ghi kết quả
"""
import argparse
import sys
from pathlib import Path

from sklearn.metrics import adjusted_rand_score

from app import db, rfm, synthetic


def main():
    ap = argparse.ArgumentParser()
    g = ap.add_mutually_exclusive_group(required=True)
    g.add_argument("--synthetic", type=int, metavar="N", help="sinh N khách mô phỏng")
    g.add_argument("--db", action="store_true", help="đọc DB theo .env")
    ap.add_argument("--dbname", help="tên DB (mặc định lấy POSTGRES_DB trong .env)")
    ap.add_argument("--seed", type=int, default=1)
    ap.add_argument("--dry-run", action="store_true", help="không ghi vào DB")
    ap.add_argument("--out", default="ket-qua-phan-khuc.txt")
    a = ap.parse_args()

    if a.synthetic:
        df = synthetic.generate(a.synthetic, a.seed)
        res = rfm.segment(df.drop(columns="true_group"))
        truth = df["true_group"]
        extra = (f"\n--- Đối chiếu với nhãn thật của dữ liệu mô phỏng ---\n"
                 f"Trùng nhóm: {(truth.values == res.labels['group'].values).mean():.1%}   "
                 f"Adjusted Rand Index: {adjusted_rand_score(truth, res.labels['group']):.3f}\n")
    else:
        with db.connect(a.dbname) as conn:
            df = db.load_rfm(conn)
            res = rfm.segment(df)
            extra = ""
            if not a.dry_run:
                extra = f"\nĐã ghi vào DB: run_id = {db.save(conn, res)}\n"

    text = rfm.report(res) + extra
    print(text)
    Path(a.out).write_text(text, encoding="utf-8-sig")   # BOM để PowerShell/Notepad đọc đúng tiếng Việt
    print(f"\n(đã lưu {a.out})", file=sys.stderr)


if __name__ == "__main__":
    main()
