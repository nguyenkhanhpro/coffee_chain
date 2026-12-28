-- V6: hai index phủ (covering) cho thống kê doanh thu và phân khúc RFM.
-- INCLUDE cho phép PostgreSQL trả lời chỉ bằng index (Index Only Scan), không đọc bảng orders.
-- Đo trên 600.000 đơn: Q1 (doanh thu theo ngày) ~100ms -> ~41ms; Q5 (RFM) ~430ms -> ~270ms.
CREATE INDEX IF NOT EXISTS idx_orders_completed_cover
    ON orders (completed_at) INCLUDE (id, branch_id, user_id, subtotal, voucher_discount, shipping_fee)
    WHERE status = 'COMPLETED';
CREATE INDEX IF NOT EXISTS idx_orders_completed_user_cover
    ON orders (user_id) INCLUDE (id, completed_at, subtotal)
    WHERE status = 'COMPLETED';
