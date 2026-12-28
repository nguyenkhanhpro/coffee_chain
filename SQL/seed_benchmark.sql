-- =====================================================================
-- Sinh dữ liệu giả để đo hiệu năng (EXPLAIN ANALYZE) và huấn luyện AI.
-- CHẠY TRÊN DATABASE RIÊNG (ví dụ: coffee_bench), KHÔNG BAO GIỜ chạy trên DB đang dùng (coffee_chain).
-- Trước khi bấm Run: kiểm tra ô chọn database trên thanh công cụ.
-- Quy mô mặc định: 5 chi nhánh, 40 sản phẩm, 3.000 khách, 60.000 đơn, ~130.000 dòng đơn.
-- Đổi quy mô bằng cách sửa 3 hằng số ở đầu: n_customers, n_orders, n_products.
-- =====================================================================
SELECT setseed(0.42);

CREATE TEMP TABLE cfg AS SELECT 3000 AS n_customers, 60000 AS n_orders, 40 AS n_products, 5 AS n_branches;

INSERT INTO branches (name, address, latitude, longitude)
SELECT 'CN Bench ' || g, g || ' Pho Bench, Ha Noi', 21.0 + g * 0.01, 105.8 + g * 0.01
FROM generate_series(1, (SELECT n_branches FROM cfg)) g;

INSERT INTO categories (name) SELECT 'Nhom Bench ' || g FROM generate_series(1, 5) g;

INSERT INTO products (category_id, name, description, base_price)
SELECT (SELECT min(id) FROM categories WHERE name LIKE 'Nhom Bench%') + (g % 5), 'Mon Bench ' || g, 'Mon thu ' || g,
       20000 + (g % 9) * 5000
FROM generate_series(1, (SELECT n_products FROM cfg)) g;

-- 1 owner + n khách hàng
INSERT INTO users (phone, zalo_id, full_name, role_id, tier_id)
VALUES ('0900000001', 'zowner-bench', 'Chu Chuoi', (SELECT id FROM roles WHERE name = 'OWNER'), NULL)
ON CONFLICT DO NOTHING;   -- DB tạo bằng Flyway có thể đã có sẵn owner

INSERT INTO users (phone, zalo_id, full_name, role_id, tier_id)
SELECT '08' || lpad(g::text, 8, '0'), 'zb' || g, 'Khach Bench ' || g,
       (SELECT id FROM roles WHERE name = 'CUSTOMER'), (SELECT min(id) FROM membership_tiers)
FROM generate_series(1, (SELECT n_customers FROM cfg)) g;

-- Đơn hàng: khách mua lệch (một số khách mua rất nhiều), 85% hoàn tất, 10% hủy, 5% đang xử lý
CREATE TEMP TABLE _u AS SELECT id, row_number() OVER (ORDER BY id) AS rn FROM users WHERE role_id = (SELECT id FROM roles WHERE name='CUSTOMER');
CREATE TEMP TABLE _b AS SELECT id, row_number() OVER (ORDER BY id) AS rn FROM branches;
CREATE TEMP TABLE _p AS SELECT id, base_price, row_number() OVER (ORDER BY id) AS rn FROM products;

INSERT INTO orders (user_id, branch_id, fulfillment_type, subtotal, status, created_at, paid_at, completed_at, cancelled_at)
SELECT u.id, b.id, 'PICKUP', 0, x.st, x.ts, x.ts + interval '1 minute',
       CASE WHEN x.st = 'COMPLETED' THEN x.ts + interval '25 minutes' END,
       CASE WHEN x.st = 'CANCELLED' THEN x.ts + interval '2 minutes' END
FROM (
    SELECT g,
           1 + floor(power(random(), 1.8) * (SELECT n_customers FROM cfg))::int AS urn,
           1 + floor(random() * (SELECT n_branches FROM cfg))::int AS brn,
           now() - random() * interval '365 days' AS ts,
           CASE WHEN r < 0.85 THEN 'COMPLETED' WHEN r < 0.95 THEN 'CANCELLED' ELSE 'PREPARING' END AS st
    FROM (SELECT g, random() AS r FROM generate_series(1, (SELECT n_orders FROM cfg)) g) q
) x
JOIN _u u ON u.rn = x.urn
JOIN _b b ON b.rn = x.brn;

-- Dòng đơn: 1-4 món/đơn, món phổ biến lệch (Zipf nhẹ).
-- LATERAL tham chiếu o.id và k để random() được tính lại cho TỪNG dòng (không bị gộp thành 1 giá trị).
INSERT INTO order_items (order_id, product_id, quantity, unit_price)
SELECT o.id, p.id, r.qty, p.base_price
FROM orders o
CROSS JOIN LATERAL generate_series(1, 1 + (o.id % 3) + (CASE WHEN o.id % 7 = 0 THEN 1 ELSE 0 END)) k
CROSS JOIN LATERAL (SELECT 1 + floor(power(random(), 2.2) * (SELECT n_products FROM cfg))::int AS prn,
                           1 + floor(random() * 3)::int AS qty
                    WHERE o.id IS NOT NULL AND k IS NOT NULL) r
JOIN _p p ON p.rn = r.prn;

-- Tuỳ chọn cho ~30% dòng đơn
INSERT INTO option_groups (name, is_required, max_choices) VALUES ('Size Bench', FALSE, 1);
INSERT INTO options (group_id, name, extra_price)
SELECT (SELECT max(id) FROM option_groups), n, e FROM (VALUES ('S', 0), ('M', 5000), ('L', 8000)) t(n, e);
INSERT INTO order_item_options (order_item_id, option_id, extra_price)
SELECT oi.id, o.id, o.extra_price
FROM order_items oi
JOIN LATERAL (SELECT id, extra_price FROM options WHERE group_id = (SELECT max(id) FROM option_groups)
              ORDER BY (oi.id * 7919 + id) % 13 LIMIT 1) o ON TRUE
WHERE oi.id % 10 < 3;

-- Tổng tiền đơn = tổng dòng (chưa tính tuỳ chọn, giống cách hệ thống lưu subtotal đơn giản)
UPDATE orders o SET subtotal = s.total
FROM (SELECT order_id, SUM(quantity * unit_price) AS total FROM order_items GROUP BY order_id) s
WHERE s.order_id = o.id;

-- Voucher: 20 voucher, ~8.000 voucher của khách, 30% đã dùng và gắn vào đơn hoàn tất
INSERT INTO vouchers (code, discount_type, discount_value, max_uses, used_count, start_at, end_at)
SELECT 'BENCH' || g, 'FIXED', 5000, 100000, 0, now() - interval '400 days', now() + interval '30 days'
FROM generate_series(1, 20) g;
INSERT INTO user_vouchers (voucher_id, user_id, source, status, issued_at)
SELECT v.id, u.id, 'ADMIN', CASE WHEN random() < 0.3 THEN 'USED' ELSE 'UNUSED' END, now() - random() * interval '365 days'
FROM generate_series(1, 8000) g
JOIN LATERAL (SELECT id FROM vouchers WHERE code LIKE 'BENCH%' ORDER BY (g * 31 + id) % 17 LIMIT 1) v ON TRUE
JOIN _u u ON u.rn = 1 + (g * 7) % (SELECT n_customers FROM cfg);
WITH uvs AS (SELECT id, row_number() OVER (ORDER BY id) AS rn FROM user_vouchers WHERE status = 'USED'),
     os  AS (SELECT id, row_number() OVER (ORDER BY id) AS rn FROM orders WHERE status = 'COMPLETED')
UPDATE orders o SET user_voucher_id = uvs.id, voucher_discount = LEAST(5000, o.subtotal)
FROM uvs JOIN os ON os.rn = uvs.rn WHERE o.id = os.id;

ANALYZE;
SELECT (SELECT count(*) FROM users) AS users, (SELECT count(*) FROM orders) AS orders,
       (SELECT count(*) FROM order_items) AS order_items, (SELECT count(*) FROM user_vouchers) AS user_vouchers;
