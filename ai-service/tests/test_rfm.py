import pandas as pd
import pytest
from sklearn.metrics import adjusted_rand_score

from app import rfm, synthetic


def test_five_distinct_groups_and_names():
    df = synthetic.generate(1500, seed=3)
    res = rfm.segment(df.drop(columns="true_group"))
    assert set(res.labels["group"]) == set(rfm.GROUP_NAMES)
    assert sorted(res.cluster_to_group.values()) == sorted(rfm.GROUP_NAMES)


def test_recovers_synthetic_truth():
    df = synthetic.generate(2000, seed=1)
    res = rfm.segment(df.drop(columns="true_group"))
    assert adjusted_rand_score(df["true_group"], res.labels["group"]) > 0.65
    assert res.silhouette > 0.3 and res.davies_bouldin < 1.2


def test_group_semantics():
    p = rfm.segment(synthetic.generate(2000, 2).drop(columns="true_group")).profile
    assert p.loc[rfm.CHURN, "avg_recency"] > 90
    assert 30 < p.loc[rfm.LAPSING, "avg_recency"] <= 120
    assert p.loc[rfm.HIGH, "avg_monetary"] == p["avg_monetary"].max()
    assert p.loc[rfm.NEW, "avg_frequency"] < p.loc[rfm.LOYAL, "avg_frequency"]


def test_deterministic():
    d = synthetic.generate(800, 5).drop(columns="true_group")
    a, b = rfm.segment(d), rfm.segment(d)
    assert (a.labels["group"] == b.labels["group"]).all()


def test_rule_based_matches_java_thresholds():
    df = pd.DataFrame({"user_id": range(6),
                       "recency": [100, 50, 5, 5, 5, 5],
                       "frequency": [9, 9, 1, 5, 5, 2],
                       "monetary": [1, 1, 1, 900, 2, 5]})
    r = rfm.rule_based(df).tolist()
    assert r[:3] == [rfm.CHURN, rfm.LAPSING, rfm.NEW]
    assert r[3] == rfm.HIGH and r[4] == rfm.LOYAL and r[5] == rfm.NEW


def test_too_few_customers():
    with pytest.raises(ValueError):
        rfm.segment(synthetic.generate(20, 1).head(6).drop(columns="true_group"))
