package com.coffeechain.module.segment.repositories;

import com.coffeechain.models.dto.responses.segment.CampaignResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
@SuppressWarnings({"SqlResolve", "SqlNoDataSourceInspection"})
public class CampaignRepository {
    private final JdbcClient jdbc;

    public Optional<String> groupName(Long id) {
        return jdbc.sql("SELECT name FROM segment_groups WHERE id = :id").param("id", id).query(String.class).optional();
    }
    public Optional<String> voucherCode(Long id) {
        return jdbc.sql("SELECT code FROM vouchers WHERE id = :id").param("id", id).query(String.class).optional();
    }
    public long totalInSegment(Long runId, Long groupId) {
        return jdbc.sql("SELECT COUNT(*) FROM customer_segments WHERE run_id = :r AND segment_group_id = :g")
                .param("r", runId).param("g", groupId).query(Long.class).single();
    }
    /** Khách còn hoạt động và chưa giữ voucher này. */
    public List<Long> eligibleAudience(Long runId, Long groupId, Long voucherId) {
        return jdbc.sql("""
                SELECT cs.user_id FROM customer_segments cs
                JOIN users u ON u.id = cs.user_id AND u.active
                WHERE cs.run_id = :r AND cs.segment_group_id = :g
                  AND NOT EXISTS (SELECT 1 FROM user_vouchers uv WHERE uv.voucher_id = :v AND uv.user_id = cs.user_id)
                ORDER BY cs.user_id""")
                .param("r", runId).param("g", groupId).param("v", voucherId).query(Long.class).list();
    }
    public long insert(String name, Long groupId, Long voucherId, Long actorId) {
        return jdbc.sql("INSERT INTO voucher_campaigns (name, segment_group_id, voucher_id, created_by) VALUES (:n, :g, :v, :a) RETURNING id")
                .param("n", name).param("g", groupId).param("v", voucherId).param("a", actorId).query(Long.class).single();
    }
    public List<CampaignResponse> list(int limit) {
        return jdbc.sql("""
                SELECT c.id, c.name, c.segment_group_id, g.name AS group_name, c.voucher_id, v.code, c.created_at,
                       COUNT(uv.id) AS issued, COUNT(uv.id) FILTER (WHERE uv.status = 'USED') AS used
                FROM voucher_campaigns c
                JOIN segment_groups g ON g.id = c.segment_group_id
                JOIN vouchers v ON v.id = c.voucher_id
                LEFT JOIN user_vouchers uv ON uv.campaign_id = c.id
                GROUP BY c.id, g.name, v.code
                ORDER BY c.created_at DESC, c.id DESC LIMIT :l""")
                .param("l", limit)
                .query((rs, n) -> new CampaignResponse(rs.getLong("id"), rs.getString("name"), rs.getLong("segment_group_id"),
                        rs.getString("group_name"), rs.getLong("voucher_id"), rs.getString("code"),
                        rs.getObject("created_at", OffsetDateTime.class).toInstant(), rs.getLong("issued"), rs.getLong("used")))
                .list();
    }
}

