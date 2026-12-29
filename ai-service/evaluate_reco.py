"""python evaluate_reco.py --db --dbname coffee_bench --out ket-qua-goi-y.txt"""
import argparse
from pathlib import Path

from app import db, reco_eval


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--db", action="store_true", required=True)
    ap.add_argument("--dbname")
    ap.add_argument("--out", default="ket-qua-goi-y.txt")
    a = ap.parse_args()
    with db.connect(a.dbname) as conn:
        items = reco_eval.load_items(conn)
    text = reco_eval.report(reco_eval.evaluate(items))
    print(text)
    Path(a.out).write_text(text, encoding="utf-8-sig")


if __name__ == "__main__":
    main()
