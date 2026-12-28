\set QUIET 1
\timing off
\pset pager off
-- tham số
\set f_month 'now() - interval ''30 days'''
\set f_year  'now() - interval ''365 days'''
\set t       'now()'
\set b       NULL
\set b1      1
SELECT id AS heavy_user FROM (SELECT user_id AS id, count(*) c FROM orders WHERE status='COMPLETED' GROUP BY 1 ORDER BY 2 DESC LIMIT 1) x \gset
\qecho '### Q1 Doanh thu theo ngày, 30 ngày, tất cả chi nhánh'
EXPLAIN (ANALYZE, BUFFERS, COSTS OFF)
SELECT to_char(date_trunc('day', o.completed_at AT TIME ZONE 'Asia/Ho_Chi_Minh'), 'YYYY-MM-DD') AS period,
       COUNT(*) AS orders, SUM(o.subtotal) AS gross, SUM(o.voucher_discount) AS discount, SUM(o.shipping_fee) AS shipping
FROM orders o
WHERE o.status = 'COMPLETED' AND o.completed_at >= :f_month AND o.completed_at < :t
  AND (CAST(:b AS BIGINT) IS NULL OR o.branch_id = :b)
GROUP BY 1 ORDER BY 1;
\qecho '### Q2 Doanh thu theo tháng, 365 ngày, một chi nhánh'
EXPLAIN (ANALYZE, BUFFERS, COSTS OFF)
SELECT to_char(date_trunc('month', o.completed_at AT TIME ZONE 'Asia/Ho_Chi_Minh'), 'YYYY-MM-DD') AS period,
       COUNT(*) AS orders, SUM(o.subtotal) AS gross, SUM(o.voucher_discount) AS discount, SUM(o.shipping_fee) AS shipping
FROM orders o
WHERE o.status = 'COMPLETED' AND o.completed_at >= :f_year AND o.completed_at < :t
  AND (CAST(:b1 AS BIGINT) IS NULL OR o.branch_id = :b1)
GROUP BY 1 ORDER BY 1;
\qecho '### Q3 Top món bán chạy, 365 ngày, tất cả chi nhánh'
EXPLAIN (ANALYZE, BUFFERS, COSTS OFF)
SELECT p.id, p.name, SUM(oi.quantity) AS qty,
       SUM(oi.quantity * (oi.unit_price + COALESCE(opt.extra, 0))) AS revenue
FROM order_items oi
JOIN orders o ON o.id = oi.order_id
JOIN products p ON p.id = oi.product_id
LEFT JOIN (SELECT order_item_id, SUM(extra_price) AS extra FROM order_item_options GROUP BY order_item_id) opt
       ON opt.order_item_id = oi.id
WHERE o.status = 'COMPLETED' AND o.completed_at >= :f_year AND o.completed_at < :t
  AND (CAST(:b AS BIGINT) IS NULL OR o.branch_id = :b)
GROUP BY p.id, p.name
ORDER BY qty DESC, p.id LIMIT 10;
\qecho '### Q4 Hiệu quả voucher'
EXPLAIN (ANALYZE, BUFFERS, COSTS OFF)
SELECT v.id, v.code, COUNT(uv.id) AS issued,
       COUNT(uv.id) FILTER (WHERE uv.status = 'USED') AS used,
       COUNT(o.id) AS completed_orders,
       COALESCE(SUM(o.voucher_discount), 0) AS discount,
       COALESCE(SUM(o.subtotal - o.voucher_discount), 0) AS revenue
FROM vouchers v
JOIN user_vouchers uv ON uv.voucher_id = v.id AND uv.issued_at >= :f_year AND uv.issued_at < :t
LEFT JOIN orders o ON o.user_voucher_id = uv.id AND o.status = 'COMPLETED'
GROUP BY v.id, v.code
ORDER BY revenue DESC, v.id;
\qecho '### Q5 Phân khúc RFM (phần SELECT)'
EXPLAIN (ANALYZE, BUFFERS, COSTS OFF)
WITH rfm AS (
    SELECT o.user_id,
           (EXTRACT(EPOCH FROM (now() - MAX(o.completed_at))) / 86400)::int AS recency,
           COUNT(*)::int AS frequency,
           SUM(o.subtotal)::bigint AS monetary
    FROM orders o
    JOIN users u ON u.id = o.user_id AND u.active
    JOIN roles r ON r.id = u.role_id AND r.name = 'CUSTOMER'
    WHERE o.status = 'COMPLETED'
    GROUP BY o.user_id
), ranked AS (
    SELECT rfm.*, PERCENT_RANK() OVER (ORDER BY monetary) AS m_rank FROM rfm
)
SELECT k.user_id, g.id FROM ranked k
JOIN segment_groups g ON g.name = CASE
    WHEN k.recency > 90 THEN 'Khách đã rời bỏ'
    WHEN k.recency > 30 THEN 'Khách sắp rời bỏ'
    WHEN k.frequency <= 2 THEN 'Khách mới'
    WHEN k.frequency >= 3 AND k.m_rank >= 0.8 THEN 'Khách giá trị cao'
    ELSE 'Khách trung thành' END;
\qecho '### Q6 Gợi ý Dành cho bạn: lọc cộng tác (khách mua nhiều nhất)'
EXPLAIN (ANALYZE, BUFFERS, COSTS OFF)
WITH mine AS (
    SELECT DISTINCT oi.product_id FROM order_items oi JOIN orders o ON o.id = oi.order_id
    WHERE o.user_id = :heavy_user AND o.status = 'COMPLETED'),
my_n AS (SELECT COUNT(*)::float8 AS n FROM mine),
bought AS (
    SELECT DISTINCT o.user_id, oi.product_id
    FROM orders o JOIN order_items oi ON oi.order_id = o.id
    JOIN users u ON u.id = o.user_id AND u.active
    WHERE o.status = 'COMPLETED' AND o.user_id <> :heavy_user),
others AS (
    SELECT b.user_id, COUNT(*)::float8 AS n, COUNT(m.product_id)::float8 AS common
    FROM bought b LEFT JOIN mine m ON m.product_id = b.product_id
    GROUP BY b.user_id),
sim AS (
    SELECT user_id, common / SQRT(n * (SELECT n FROM my_n)) AS s
    FROM others WHERE common > 0 ORDER BY s DESC, user_id LIMIT 50)
SELECT b.product_id, SUM(sim.s) AS score
FROM sim JOIN bought b ON b.user_id = sim.user_id
GROUP BY b.product_id;
\qecho '### Q7 Thường mua cùng: đồng xuất hiện trong giỏ {1,2}'
EXPLAIN (ANALYZE, BUFFERS, COSTS OFF)
WITH base AS (
    SELECT DISTINCT oi.order_id, oi.product_id
    FROM order_items oi JOIN orders o ON o.id = oi.order_id WHERE o.status = 'COMPLETED'),
freq AS (SELECT product_id, COUNT(*)::float8 AS n FROM base GROUP BY product_id),
pairs AS (
    SELECT b1.product_id AS p, b2.product_id AS q, COUNT(*)::float8 AS cooc
    FROM base b1 JOIN base b2 ON b2.order_id = b1.order_id AND b2.product_id <> b1.product_id
    WHERE b1.product_id IN (1,2) GROUP BY b1.product_id, b2.product_id)
SELECT pairs.q, SUM(pairs.cooc / SQRT(fp.n * fq.n)) AS score
FROM pairs JOIN freq fp ON fp.product_id = pairs.p JOIN freq fq ON fq.product_id = pairs.q
WHERE pairs.q NOT IN (1,2)
GROUP BY pairs.q;
\qecho '### Q8 Nhân viên xem đơn của chi nhánh theo trạng thái (trang đầu)'
EXPLAIN (ANALYZE, BUFFERS, COSTS OFF)
SELECT * FROM orders WHERE branch_id = 1 AND status = 'PREPARING' ORDER BY created_at DESC LIMIT 20;
\qecho '### Q9 Khách xem lịch sử đơn của mình (trang đầu)'
EXPLAIN (ANALYZE, BUFFERS, COSTS OFF)
SELECT * FROM orders WHERE user_id = :heavy_user ORDER BY created_at DESC LIMIT 20;
\qecho '### Q10 Sổ audit theo thực thể'
EXPLAIN (ANALYZE, BUFFERS, COSTS OFF)
SELECT * FROM audit_logs WHERE entity_type = 'ORDER' AND created_at >= now() - interval '7 days' ORDER BY created_at DESC LIMIT 50;
