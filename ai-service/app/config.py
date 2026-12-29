"""Cấu hình. Thứ tự ưu tiên: biến môi trường > file .env (thư mục dự án) > mặc định."""
import os
from pathlib import Path


def _load_dotenv() -> dict[str, str]:
    """Gộp mọi .env từ thư mục hiện tại lên các thư mục cha. File gần hơn thắng, nhưng giá trị rỗng không đè giá trị có."""
    here = Path(__file__).resolve().parent.parent
    out: dict[str, str] = {}
    seen = set()
    for d in [Path.cwd(), here, *here.parents]:
        f = d / ".env"
        if f in seen or not f.is_file():
            continue
        seen.add(f)
        try:
            text = f.read_text(encoding="utf-8-sig")
        except UnicodeDecodeError:
            text = f.read_text(encoding="utf-16")
        for line in text.splitlines():
            line = line.strip()
            if line.startswith("export "):
                line = line[7:]
            if not line or line.startswith("#") or "=" not in line:
                continue
            k, v = line.split("=", 1)
            k, v = k.strip(), v.strip().strip('"').strip("'")
            if v and k not in out:
                out[k] = v
    return out


_ENV = _load_dotenv()


def get(*names: str, default: str = "") -> str:
    for n in names:
        if os.getenv(n):
            return os.environ[n]
    for n in names:
        if _ENV.get(n):
            return _ENV[n]
    return default


def db_params(dbname: str | None = None) -> dict:
    """Tham số kết nối psycopg (truyền riêng từng trường nên mật khẩu có ký tự đặc biệt vẫn đúng)."""
    return dict(
        host=get("DB_HOST", "POSTGRES_HOST", default="localhost"),
        port=int(get("DB_PORT", "POSTGRES_PORT", default="5432")),
        user=get("DB_USER", "POSTGRES_USER", default="coffee"),
        password=get("DB_PASSWORD", "POSTGRES_PASSWORD"),
        dbname=dbname or get("DB_NAME", "POSTGRES_DB", default="coffee_chain"),
    )


AI_SERVICE_KEY = get("AI_SERVICE_KEY")

N_CLUSTERS = 5          # 5 nhóm khách theo bảng segment_groups
LAPSE_DAYS = 30         # trùng với bản quy tắc bên Java
CHURN_DAYS = 90
HIGH_VALUE_PERCENTILE = 0.8
RANDOM_STATE = 42
