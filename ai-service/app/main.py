"""HTTP nội bộ để backend Java gọi: POST /segments/run."""
from fastapi import Depends, FastAPI, Header, HTTPException

from . import config, db, rfm

app = FastAPI(title="Coffee Chain AI Service")


def _auth(x_internal_key: str = Header(default="")):
    if config.AI_SERVICE_KEY and x_internal_key != config.AI_SERVICE_KEY:
        raise HTTPException(status_code=401, detail="invalid key")


@app.get("/health")
def health():
    return {"status": "ok"}


@app.post("/segments/run", dependencies=[Depends(_auth)])
def run_segments():
    with db.connect() as conn:
        df = db.load_rfm(conn)
        try:
            res = rfm.segment(df)
        except ValueError as e:
            raise HTTPException(status_code=422, detail=str(e))
        run_id = db.save(conn, res)
    return {"runId": run_id, "customers": len(res.labels), "k": res.k,
            "silhouette": round(res.silhouette, 4), "daviesBouldin": round(res.davies_bouldin, 4),
            "agreementWithRules": round(res.vs_rules["agreement"], 4),
            "groups": {g: int(c) for g, c in res.profile["customers"].items()}}
