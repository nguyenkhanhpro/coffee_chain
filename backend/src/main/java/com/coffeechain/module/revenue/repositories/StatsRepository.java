package com.coffeechain.module.revenue.repositories;

import com.coffeechain.models.dto.responses.revenue.RevenueResponse;
import com.coffeechain.models.dto.responses.revenue.TopProductResponse;
import com.coffeechain.models.dto.responses.revenue.VoucherEffectResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;

@Repository
@RequiredArgsConstructor
@SuppressWarnings({"SqlResolve", "SqlNoDataSourceInspection"})
public class StatsRepository {
    private final JdbcClient jdbc;

    public List<RevenueResponse.Point> series(OffsetDateTime from, OffsetDateTime to, Long branchId, String unit /* day|month */) {
        return jdbc.sql("""
                SELECT to_char(date_trunc('%s', o.completed_at AT TIME ZONE 'Asia/Ho_Chi_Minh'), 'YYYY-MM-DD') AS period,
                       COUNT(*) AS orders, SUM(o.subtotal) AS gross, SUM(o.voucher_discount) AS discount, SUM(o.shipping_fee) AS shipping
                FROM orders o
                WHERE o.status = 'COMPLETED' AND o.completed_at >= :f AND o.completed_at < :t
                  AND (CAST(:b AS BIGINT) IS NULL OR o.branch_id = :b)
                GROUP BY 1 ORDER BY 1""".formatted(unit))
                .param("f", from).param("t", to).param("b", branchId)
                .query((rs, n) -> { long g = rs.getLong("gross"), d = rs.getLong("discount"), s = rs.getLong("shipping");
                    return new RevenueResponse.Point(rs.getString("period"), rs.getLong("orders"), g, d, s, g - d + s); }).list();
    }

    public List<RevenueResponse.BranchRow> byBranch(OffsetDateTime from, OffsetDateTime to) {
        return jdbc.sql("""
                SELECT b.id, b.name, COUNT(*) AS orders, SUM(o.subtotal) AS gross, SUM(o.voucher_discount) AS discount, SUM(o.shipping_fee) AS shipping
                FROM orders o JOIN branches b ON b.id = o.branch_id
                WHERE o.status = 'COMPLETED' AND o.completed_at >= :f AND o.completed_at < :t
                GROUP BY b.id, b.name
                ORDER BY SUM(o.subtotal - o.voucher_discount + o.shipping_fee) DESC, b.id""")
                .param("f", from).param("t", to)
                .query((rs, n) -> { long g = rs.getLong("gross"), d = rs.getLong("discount"), s = rs.getLong("shipping");
                    return new RevenueResponse.BranchRow(rs.getLong("id"), rs.getString("name"), rs.getLong("orders"), g, d, s, g - d + s); }).list();
    }

    public List<TopProductResponse> topProducts(OffsetDateTime from, OffsetDateTime to, Long branchId, boolean byRevenue, int limit) {
        String order = byRevenue ? "revenue DESC, qty DESC" : "qty DESC, revenue DESC";
        return jdbc.sql("""
                SELECT p.id, p.name, SUM(oi.quantity) AS qty,
                       SUM(oi.quantity * (oi.unit_price + COALESCE(opt.extra, 0))) AS revenue
                FROM order_items oi
                JOIN orders o ON o.id = oi.order_id
                JOIN products p ON p.id = oi.product_id
                LEFT JOIN (SELECT order_item_id, SUM(extra_price) AS extra FROM order_item_options GROUP BY order_item_id) opt
                       ON opt.order_item_id = oi.id
                WHERE o.status = 'COMPLETED' AND o.completed_at >= :f AND o.completed_at < :t
                  AND (CAST(:b AS BIGINT) IS NULL OR o.branch_id = :b)
                GROUP BY p.id, p.name
                ORDER BY %s, p.id LIMIT :l""".formatted(order))
                .param("f", from).param("t", to).param("b", branchId).param("l", limit)
                .query((rs, n) -> new TopProductResponse(rs.getLong("id"), rs.getString("name"), rs.getLong("qty"), rs.getLong("revenue"))).list();
    }

    public List<VoucherEffectResponse> voucherEffectiveness(OffsetDateTime from, OffsetDateTime to) {
        return jdbc.sql("""
                SELECT v.id, v.code, COUNT(uv.id) AS issued,
                       COUNT(uv.id) FILTER (WHERE uv.status = 'USED') AS used,
                       COUNT(o.id) AS completed_orders,
                       COALESCE(SUM(o.voucher_discount), 0) AS discount,
                       COALESCE(SUM(o.subtotal - o.voucher_discount), 0) AS revenue
                FROM vouchers v
                JOIN user_vouchers uv ON uv.voucher_id = v.id AND uv.issued_at >= :f AND uv.issued_at < :t
                LEFT JOIN orders o ON o.user_voucher_id = uv.id AND o.status = 'COMPLETED'
                GROUP BY v.id, v.code
                ORDER BY revenue DESC, v.id""")
                .param("f", from).param("t", to)
                .query((rs, n) -> { long issued = rs.getLong("issued"), used = rs.getLong("used");
                    double rate = issued == 0 ? 0 : Math.round(used * 10000.0 / issued) / 10000.0;
                    return new VoucherEffectResponse(rs.getLong("id"), rs.getString("code"), issued, used, rate,
                            rs.getLong("completed_orders"), rs.getLong("discount"), rs.getLong("revenue")); }).list();
    }
}
