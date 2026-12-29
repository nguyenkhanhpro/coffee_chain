import pandas as pd

from app import reco_eval as R


def _items(rows):
    return pd.DataFrame(rows, columns=["order_id", "user_id", "completed_at", "product_id", "qty"])


def test_split_uses_last_order_and_needs_two_orders():
    t = pd.Timestamp("2026-01-01")
    items = _items([
        (1, 10, t, 1, 1), (2, 10, t + pd.Timedelta(days=1), 2, 1),   # khách 10: 2 đơn -> đơn 2 là test
        (3, 20, t, 1, 1),                                            # khách 20: 1 đơn -> không vào test
    ])
    train, test = R.split(items)
    assert set(test["order_id"]) == {2}
    assert set(train["order_id"]) == {1, 3}


def test_metrics():
    hit, prec, rec, ndcg = R._metrics([5, 6, 7], {6, 9}, 3)
    assert hit == 1.0 and abs(prec - 1 / 3) < 1e-9 and abs(rec - 0.5) < 1e-9
    assert 0 < ndcg < 1
    assert R._metrics([1, 2], {3}, 2) == (0.0, 0.0, 0.0, 0.0)


def test_cooccurrence_recommends_partner():
    t = pd.Timestamp("2026-01-01")
    rows, oid = [], 0
    for u in range(1, 31):                       # ai mua món 1 cũng mua món 2; món 3 mua riêng
        for d in range(3):
            oid += 1
            ts = t + pd.Timedelta(days=d)
            rows += [(oid, u, ts, 1, 1), (oid, u, ts, 2, 1)] if u % 2 else [(oid, u, ts, 3, 1)]
    m = R.Model(_items(rows))
    assert m.together(1, 1, "together") == [2]
    assert m.together(2, 1, "together") == [1]
