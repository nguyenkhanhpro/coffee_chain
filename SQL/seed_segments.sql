-- =====================================================================
-- Seed khách hàng có CẤU TRÚC (5 kiểu hành vi + 3 gu mua + combo) để thử phân khúc RFM + gợi ý.
-- CHỈ CHẠY TRÊN DB TRỐNG VỪA TẠO MỚI (Flyway đã migrate, chưa có đơn), tên DB chứa "bench" hoặc "seg".
-- Script tự từ chối nếu DB đã có đơn hàng hoặc tên DB không hợp lệ -> không thể chạy nhầm vào coffee_chain.
-- Nhãn thật nằm trong zalo_id: zsN<k> mới, zsL trung thành, zsH giá trị cao, zsP sắp rời bỏ, zsC đã rời bỏ.
-- =====================================================================
-- Toàn bộ nằm trong MỘT giao dịch: nếu điều kiện chặn báo lỗi thì mọi lệnh sau đó bị bỏ qua và không ghi gì.
BEGIN;

DO $$
BEGIN
    IF current_database() !~ '(bench|seg)' THEN
        RAISE EXCEPTION 'DB % không phải DB thử nghiệm (tên phải chứa bench hoặc seg)', current_database();
    END IF;
    IF (SELECT count(*) FROM orders) > 0 THEN
        RAISE EXCEPTION 'DB đã có đơn hàng. Hãy tạo DB trống mới rồi chạy lại.';
    END IF;
END $$;

SELECT setseed(0.7);
CREATE TEMP TABLE cfg AS SELECT 2000 AS n_customers;

INSERT INTO branches (name, address, latitude, longitude)
SELECT 'CN Seg ' || g, g || ' Pho Seg, Ha Noi', 21.0 + g * 0.01, 105.8 + g * 0.01 FROM generate_series(1, 3) g;

-- 3 nhóm hàng = 3 gu: 1 Ca phe, 2 Tra, 3 Banh. Mỗi nhóm 8 món.
INSERT INTO categories (name) VALUES ('Ca phe Seg'), ('Tra Seg'), ('Banh Seg');
INSERT INTO products (category_id, name, description, base_price)
SELECT c.id, c.name || ' mon ' || g, 'Mon ' || g, 25000 + g * 3000
FROM (SELECT id, name, row_number() OVER (ORDER BY id) AS cn FROM categories WHERE name LIKE '% Seg') c
CROSS JOIN generate_series(1, 8) g;

-- Khách: archetype theo tỉ lệ 30/30/10/15/15, gu = 1..3
CREATE TEMP TABLE _c AS
SELECT g, a.arch,
       1 + (g % 3) AS taste,
       CASE a.arch
         WHEN 'N' THEN 1 + floor(random()*2)::int
         WHEN 'L' THEN 3 + floor(random()*8)::int
         WHEN 'H' THEN 10 + floor(random()*21)::int
         WHEN 'P' THEN 2 + floor(random()*14)::int
         ELSE 1 + floor(random()*10)::int END AS n_ord,
       CASE a.arch
         WHEN 'N' THEN 1 + random()*28
         WHEN 'L' THEN 1 + random()*24
         WHEN 'H' THEN 1 + random()*19
         WHEN 'P' THEN 31 + random()*58
         ELSE 91 + random()*270 END AS last_days
FROM generate_series(1, (SELECT n_customers FROM cfg)) g
CROSS JOIN LATERAL (SELECT CASE WHEN g % 20 < 6 THEN 'N' WHEN g % 20 < 12 THEN 'L' WHEN g % 20 < 14 THEN 'H'
                                WHEN g % 20 < 17 THEN 'P' ELSE 'C' END AS arch) a;

INSERT INTO users (phone, zalo_id, full_name, role_id, tier_id)
SELECT '07' || lpad(g::text, 8, '0'), 'zs' || arch || g, 'Khach Seg ' || g,
       (SELECT id FROM roles WHERE name = 'CUSTOMER'), (SELECT min(id) FROM membership_tiers)
FROM _c;

CREATE TEMP TABLE _u AS SELECT u.id, c.g, c.arch, c.taste, c.n_ord, c.last_days
FROM _c c JOIN users u ON u.zalo_id = 'zs' || c.arch || c.g;
CREATE TEMP TABLE _b AS SELECT id, row_number() OVER (ORDER BY id) AS rn FROM branches WHERE name LIKE 'CN Seg %';

-- Đơn hoàn tất: đơn mới nhất cách đây last_days ngày, các đơn khác lùi dần (tối đa 150 ngày trước đó)
INSERT INTO orders (user_id, branch_id, fulfillment_type, subtotal, status, created_at, paid_at, completed_at)
SELECT u.id, b.id, 'PICKUP', 0, 'COMPLETED', ts, ts + interval '1 minute', ts + interval '25 minutes'
FROM _u u
CROSS JOIN LATERAL generate_series(1, u.n_ord) k
CROSS JOIN LATERAL (SELECT now() - (u.last_days + CASE WHEN k = 1 THEN 0 ELSE random() * 150 END) * interval '1 day' AS ts
                    WHERE k IS NOT NULL AND u.id IS NOT NULL) t
JOIN _b b ON b.rn = 1 + (u.g + k) % 3;

-- Dòng đơn: 75% món thuộc gu của khách, 25% ngẫu nhiên. Khách giá trị cao mua nhiều món/đơn.
INSERT INTO order_items (order_id, product_id, quantity, unit_price)
SELECT o.id, p.id, 1 + floor(random() * (CASE WHEN u.arch = 'H' THEN 3 ELSE 2 END))::int, p.base_price
FROM orders o
JOIN _u u ON u.id = o.user_id
CROSS JOIN LATERAL generate_series(1, CASE WHEN u.arch = 'H' THEN 3 + (o.id % 3) ELSE 1 + (o.id % 3) END) k
CROSS JOIN LATERAL (SELECT CASE WHEN random() < 0.75 THEN u.taste ELSE 1 + floor(random()*3)::int END AS cat,
                           1 + floor(random()*8)::int AS pn
                    WHERE o.id IS NOT NULL AND k IS NOT NULL) r
JOIN LATERAL (SELECT pr.id, pr.base_price FROM products pr JOIN categories c ON c.id = pr.category_id
              WHERE c.name = (ARRAY['Ca phe Seg','Tra Seg','Banh Seg'])[r.cat]
              ORDER BY pr.id OFFSET r.pn - 1 LIMIT 1) p ON TRUE;

-- Combo: 35% đơn có món "Ca phe mon 1" thì mua kèm "Banh mon 1" (tạo quan hệ Thường mua cùng)
INSERT INTO order_items (order_id, product_id, quantity, unit_price)
SELECT DISTINCT ON (oi.order_id) oi.order_id, bp.id, 1, bp.base_price
FROM order_items oi
JOIN products cp ON cp.id = oi.product_id AND cp.name = 'Ca phe Seg mon 1'
JOIN products bp ON bp.name = 'Banh Seg mon 1'
WHERE oi.order_id % 100 < 35
  AND NOT EXISTS (SELECT 1 FROM order_items x WHERE x.order_id = oi.order_id AND x.product_id = bp.id);

UPDATE orders o SET subtotal = s.total
FROM (SELECT order_id, SUM(quantity * unit_price) AS total FROM order_items GROUP BY order_id) s
WHERE s.order_id = o.id;

ANALYZE;
SELECT substr(zalo_id, 3, 1) AS kieu, count(DISTINCT u.id) AS khach, count(o.id) AS don,
       round(avg(EXTRACT(EPOCH FROM (now() - lastd)) / 86400)) AS r_tb
FROM users u JOIN orders o ON o.user_id = u.id
JOIN LATERAL (SELECT max(completed_at) AS lastd FROM orders WHERE user_id = u.id) l ON TRUE
WHERE u.zalo_id LIKE 'zs_%' GROUP BY 1 ORDER BY 1;

COMMIT;