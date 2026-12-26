package com.coffeechain.module.segment.repositories;

import com.coffeechain.models.dto.responses.segment.SegmentCustomerResponse;
import com.coffeechain.models.dto.responses.segment.SegmentOverviewResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
@SuppressWarnings({"SqlResolve", "SqlNoDataSourceInspection"})
public class SegmentRepository {
    private final JdbcClient jdbc;

    public Optional<Long> latestRunId() {
        return jdbc.sql("SELECT id FROM segment_runs ORDER BY run_at DESC, id DESC LIMIT 1").query(Long.class).optional();
    }

    public Optional<SegmentOverviewResponse.Run> run(Long id) {
        return jdbc.sql("SELECT id, run_at, n_clusters, silhouette, davies_bouldin FROM segment_runs WHERE id = :id")
                .param("id", id)
                .query((rs, n) -> {
                    int k = rs.getInt("n_clusters"); boolean kNull = rs.wasNull();
                    return new SegmentOverviewResponse.Run(rs.getLong("id"),
                            rs.getObject("run_at", OffsetDateTime.class).toInstant(),
                            kNull ? null : k, rs.getBigDecimal("silhouette"), rs.getBigDecimal("davies_bouldin"));
                }).optional();
    }

    public long createRun() {
        return jdbc.sql("INSERT INTO segment_runs (n_clusters) VALUES (NULL) RETURNING id").query(Long.class).single();
    }

    /** Tính RFM từ đơn COMPLETED của khách đang hoạt động và ghi nhóm của từng khách. Trả về số khách đã ghi. */
    public int insertSegments(long runId, int lapseDays, int churnDays) {
        return jdbc.sql("""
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
                INSERT INTO customer_segments (user_id, segment_group_id, run_id, recency, frequency, monetary)
                SELECT k.user_id, g.id, :run, k.recency, k.frequency, k.monetary
                FROM ranked k
                JOIN segment_groups g ON g.name = CASE
                    WHEN k.recency > :churn THEN 'Khách đã rời bỏ'
                    WHEN k.recency > :lapse THEN 'Khách sắp rời bỏ'
                    WHEN k.frequency <= 2 THEN 'Khách mới'
                    WHEN k.frequency >= 3 AND k.m_rank >= 0.8 THEN 'Khách giá trị cao'
                    ELSE 'Khách trung thành' END""")
                .param("run", runId).param("lapse", lapseDays).param("churn", churnDays).update();
    }

    public List<SegmentOverviewResponse.GroupStat> groupStats(Long runId) {
        return jdbc.sql("""
                SELECT g.id, g.name, g.description, g.suggested_voucher, COUNT(cs.id) AS customers,
                       COALESCE(AVG(cs.recency), 0) AS avg_r, COALESCE(AVG(cs.frequency), 0) AS avg_f,
                       COALESCE(AVG(cs.monetary), 0) AS avg_m
                FROM segment_groups g
                LEFT JOIN customer_segments cs ON cs.segment_group_id = g.id AND cs.run_id = CAST(:run AS BIGINT)
                GROUP BY g.id ORDER BY g.id""")
                .param("run", runId)
                .query((rs, n) -> new SegmentOverviewResponse.GroupStat(rs.getLong("id"), rs.getString("name"),
                        rs.getString("description"), rs.getString("suggested_voucher"), rs.getLong("customers"),
                        round1(rs.getDouble("avg_r")), round1(rs.getDouble("avg_f")), round1(rs.getDouble("avg_m"))))
                .list();
    }

    public boolean groupExists(Long groupId) {
        return jdbc.sql("SELECT COUNT(*) FROM segment_groups WHERE id = :g").param("g", groupId).query(Long.class).single() > 0;
    }

    public long countCustomers(Long runId, Long groupId) {
        return jdbc.sql("SELECT COUNT(*) FROM customer_segments WHERE run_id = :r AND segment_group_id = :g")
                .param("r", runId).param("g", groupId).query(Long.class).single();
    }

    public List<SegmentCustomerResponse> customers(Long runId, Long groupId, int size, long offset) {
        return jdbc.sql("""
                SELECT cs.user_id, u.full_name, u.phone, cs.recency, cs.frequency, cs.monetary
                FROM customer_segments cs JOIN users u ON u.id = cs.user_id
                WHERE cs.run_id = :r AND cs.segment_group_id = :g
                ORDER BY cs.monetary DESC, cs.user_id LIMIT :size OFFSET :off""")
                .param("r", runId).param("g", groupId).param("size", size).param("off", offset)
                .query((rs, n) -> new SegmentCustomerResponse(rs.getLong("user_id"), rs.getString("full_name"),
                        maskPhone(rs.getString("phone")), rs.getInt("recency"), rs.getInt("frequency"), rs.getLong("monetary")))
                .list();
    }

    private static double round1(double v) { return Math.round(v * 10) / 10.0; }

    /** Che số điện thoại (NF16): giữ 3 số đầu và 2 số cuối. */
    private static String maskPhone(String p) {
        if (p == null || p.length() < 6) return p;
        return p.substring(0, 3) + "*".repeat(p.length() - 5) + p.substring(p.length() - 2);
    }
}

