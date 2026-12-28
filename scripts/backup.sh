#!/bin/sh
# Sao lưu PostgreSQL ra file .dump (định dạng custom, đã nén), kiểm tra tính toàn vẹn, xóa bản cũ.
# Dùng các biến PGHOST, PGPORT, PGUSER, PGPASSWORD, PGDATABASE như công cụ psql.
#   sh scripts/backup.sh [thư_mục_đích]      (mặc định: ./backups)
#   BACKUP_KEEP_DAYS=14 sh scripts/backup.sh
set -eu
OUT_DIR="${1:-./backups}"
KEEP_DAYS="${BACKUP_KEEP_DAYS:-7}"
DB="${PGDATABASE:?Hãy đặt biến PGDATABASE}"
mkdir -p "$OUT_DIR"
FILE="$OUT_DIR/${DB}_$(date +%Y%m%d_%H%M%S).dump"

echo "[backup] $(date '+%F %T') bắt đầu: $DB -> $FILE"
pg_dump --format=custom --no-owner --file="$FILE" "$DB"

# Kiểm tra: file không rỗng và pg_restore đọc được mục lục
[ -s "$FILE" ] || { echo "[backup] LỖI: file rỗng"; rm -f "$FILE"; exit 1; }
pg_restore --list "$FILE" > /dev/null || { echo "[backup] LỖI: file hỏng"; exit 1; }

SIZE=$(wc -c < "$FILE")
echo "[backup] xong: $SIZE byte"
# Xóa bản cũ hơn KEEP_DAYS ngày
find "$OUT_DIR" -name "${DB}_*.dump" -type f -mtime +"$KEEP_DAYS" -print -delete | sed 's/^/[backup] đã xóa bản cũ: /'
