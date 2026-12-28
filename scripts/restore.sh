#!/bin/sh
# Khôi phục một bản sao lưu vào một database MỚI (an toàn, không ghi đè dữ liệu đang dùng) rồi in số dòng các bảng chính.
#   sh scripts/restore.sh backups/coffee_chain_20261227_120000.dump [tên_db_đích]
# Tên DB đích mặc định: coffee_restore_test (sẽ bị xóa và tạo lại).
# Dùng PGHOST, PGPORT, PGUSER, PGPASSWORD như psql. Tài khoản cần quyền CREATE DATABASE.
set -eu
FILE="${1:?Cách dùng: restore.sh <file.dump> [tên_db_đích]}"
TARGET="${2:-coffee_restore_test}"
[ -f "$FILE" ] || { echo "Không thấy file: $FILE"; exit 1; }
case "$TARGET" in
  coffee_chain|postgres) echo "Từ chối: không khôi phục đè lên '$TARGET'. Chọn tên DB khác."; exit 1;;
esac

echo "[restore] tạo lại database $TARGET"
psql -v ON_ERROR_STOP=1 -d postgres -c "DROP DATABASE IF EXISTS \"$TARGET\"" -c "CREATE DATABASE \"$TARGET\""
echo "[restore] nạp $FILE"
pg_restore --no-owner --exit-on-error -d "$TARGET" "$FILE"
echo "[restore] xong. Số dòng các bảng chính trong $TARGET:"
psql -d "$TARGET" -At -F ' | ' -c "
  SELECT 'users', count(*) FROM users UNION ALL
  SELECT 'orders', count(*) FROM orders UNION ALL
  SELECT 'order_items', count(*) FROM order_items UNION ALL
  SELECT 'vouchers', count(*) FROM vouchers UNION ALL
  SELECT 'wallet_transactions', count(*) FROM wallet_transactions UNION ALL
  SELECT 'audit_logs', count(*) FROM audit_logs"
