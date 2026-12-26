package com.coffeechain.module.recommendation.repositories;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.*;

@Repository
@RequiredArgsConstructor
@SuppressWarnings({"SqlResolve", "SqlNoDataSourceInspection"})
public class RecommendationRepository {
    private final JdbcClient jdbc;

    public record ProductRow(long id, String name, long categoryId, long basePrice, long price) {}

    private static final String COLS = "p.id, p.name, p.category_id, p.base_price, COALESCE(bp.price_override, p.base_price) AS price";
    private static final String MENU = """
            FROM products p
            JOIN categories c ON c.id = p.category_id
            LEFT JOIN branch_products bp ON bp.product_id = p.id AND bp.branch_id = :menu""";
    private static final String AVAILABLE = "p.active AND c.active AND COALESCE(bp.available, TRUE) AND NOT COALESCE(bp.sold_out, FALSE)";
    private static final String HOUR = "EXTRACT(HOUR FROM o.completed_at AT TIME ZONE 'Asia/Ho_Chi_Minh')";

    private static ProductRow row(ResultSet rs, int n) throws SQLException {
        return new ProductRow(rs.getLong("id"), rs.getString("name"), rs.getLong("category_id"),
                rs.getLong("base_price"), rs.getLong("price"));
    }

    private static Set<Long> nonEmpty(Collection<Long> ids) {
        Set<Long> s = new LinkedHashSet<>(ids);
        s.add(-1L);                       // tránh IN () rỗng
        return s;
    }

    public boolean branchActive(Long id) {
        return jdbc.sql("SELECT active FROM branches WHERE id = :id").param("id", id)
                .query(Boolean.class).optional().orElse(false);
    }

    /** Số đơn hoàn tất của khách có từng món. */
    public Map<Long, Long> personalCounts(Long userId) {
        Map<Long, Long> m = new LinkedHashMap<>();
        jdbc.sql("""
                SELECT oi.product_id, COUNT(DISTINCT o.id) AS n
                FROM order_items oi JOIN orders o ON o.id = oi.order_id
                WHERE o.user_id = :u AND o.status = 'COMPLETED'
                GROUP BY oi.product_id""").param("u", userId)
                .query((rs, i) -> { m.put(rs.getLong(1), rs.getLong(2)); return null; }).list();
        return m;
    }

    /** Lọc cộng tác theo người dùng: cosine giữa tập món đã mua, cộng điểm tương tự của các khách giống nhất. */
    public Map<Long, Double> userBasedScores(Long userId, int topUsers) {
        Map<Long, Double> m = new LinkedHashMap<>();
        jdbc.sql("""
                WITH mine AS (
                    SELECT DISTINCT oi.product_id FROM order_items oi JOIN orders o ON o.id = oi.order_id
                    WHERE o.user_id = :u AND o.status = 'COMPLETED'),
                my_n AS (SELECT COUNT(*)::float8 AS n FROM mine),
                bought AS (
                    SELECT DISTINCT o.user_id, oi.product_id
                    FROM orders o JOIN order_items oi ON oi.order_id = o.id
                    JOIN users u ON u.id = o.user_id AND u.active
                    WHERE o.status = 'COMPLETED' AND o.user_id <> :u),
                others AS (
                    SELECT b.user_id, COUNT(*)::float8 AS n, COUNT(m.product_id)::float8 AS common
                    FROM bought b LEFT JOIN mine m ON m.product_id = b.product_id
                    GROUP BY b.user_id),
                sim AS (
                    SELECT user_id, common / SQRT(n * (SELECT n FROM my_n)) AS s
                    FROM others WHERE common > 0 ORDER BY s DESC, user_id LIMIT :top)
                SELECT b.product_id, SUM(sim.s) AS score
                FROM sim JOIN bought b ON b.user_id = sim.user_id
                GROUP BY b.product_id""").param("u", userId).param("top", topUsers)
                .query((rs, i) -> { m.put(rs.getLong(1), rs.getDouble(2)); return null; }).list();
        return m;
    }

    /** Điểm đồng xuất hiện của các món khác với tập món đã chọn: cooc / sqrt(n_p * n_q). */
    public Map<Long, Double> coOccurrence(Collection<Long> productIds) {
        Map<Long, Double> m = new LinkedHashMap<>();
        Set<Long> ids = nonEmpty(productIds);
        jdbc.sql("""
                WITH base AS (
                    SELECT DISTINCT oi.order_id, oi.product_id
                    FROM order_items oi JOIN orders o ON o.id = oi.order_id WHERE o.status = 'COMPLETED'),
                freq AS (SELECT product_id, COUNT(*)::float8 AS n FROM base GROUP BY product_id),
                pairs AS (
                    SELECT b1.product_id AS p, b2.product_id AS q, COUNT(*)::float8 AS cooc
                    FROM base b1 JOIN base b2 ON b2.order_id = b1.order_id AND b2.product_id <> b1.product_id
                    WHERE b1.product_id IN (:ids) GROUP BY b1.product_id, b2.product_id)
                SELECT pairs.q, SUM(pairs.cooc / SQRT(fp.n * fq.n)) AS score
                FROM pairs JOIN freq fp ON fp.product_id = pairs.p JOIN freq fq ON fq.product_id = pairs.q
                WHERE pairs.q NOT IN (:ids)
                GROUP BY pairs.q""").param("ids", ids)
                .query((rs, i) -> { m.put(rs.getLong(1), rs.getDouble(2)); return null; }).list();
        return m;
    }

    /** Chỉ giữ món đang bán tại chi nhánh. */
    public List<ProductRow> available(Long menuBranch, Collection<Long> ids) {
        return jdbc.sql("SELECT " + COLS + " " + MENU + " WHERE " + AVAILABLE + " AND p.id IN (:ids)")
                .param("menu", menuBranch).param("ids", nonEmpty(ids)).query(RecommendationRepository::row).list();
    }

    /** Món bán chạy. salesBranch = null: toàn chuỗi. Khung giờ [fromHour, toHour) theo giờ Việt Nam, null = cả ngày. */
    public List<ProductRow> bestsellers(Long menuBranch, Long salesBranch, Integer fromHour, Integer toHour,
                                        int days, Collection<Long> exclude, int limit) {
        String slot = fromHour == null ? ""
                : fromHour < toHour ? " AND " + HOUR + " >= " + fromHour + " AND " + HOUR + " < " + toHour
                : " AND (" + HOUR + " >= " + fromHour + " OR " + HOUR + " < " + toHour + ")";
        return jdbc.sql("SELECT " + COLS + ", SUM(oi.quantity) AS qty FROM order_items oi "
                        + "JOIN orders o ON o.id = oi.order_id JOIN products p ON p.id = oi.product_id "
                        + "JOIN categories c ON c.id = p.category_id "
                        + "LEFT JOIN branch_products bp ON bp.product_id = p.id AND bp.branch_id = :menu "
                        + "WHERE o.status = 'COMPLETED' AND o.completed_at >= now() - (:days * INTERVAL '1 day') "
                        + "AND (CAST(:sales AS BIGINT) IS NULL OR o.branch_id = :sales) "
                        + "AND " + AVAILABLE + " AND p.id NOT IN (:ex)" + slot
                        + " GROUP BY p.id, p.name, p.category_id, p.base_price, bp.price_override "
                        + "ORDER BY qty DESC, p.id LIMIT :limit")
                .param("menu", menuBranch).param("sales", salesBranch, Types.BIGINT).param("days", days)
                .param("ex", nonEmpty(exclude)).param("limit", limit)
                .query(RecommendationRepository::row).list();
    }

    /** Phương án cuối: bất kỳ món còn bán (hệ thống chưa có đơn nào). */
    public List<ProductRow> anyAvailable(Long menuBranch, Collection<Long> exclude, int limit) {
        return jdbc.sql("SELECT " + COLS + " " + MENU + " WHERE " + AVAILABLE + " AND p.id NOT IN (:ex) ORDER BY p.id LIMIT :limit")
                .param("menu", menuBranch).param("ex", nonEmpty(exclude)).param("limit", limit)
                .query(RecommendationRepository::row).list();
    }
}
