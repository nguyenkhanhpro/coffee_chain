package com.coffeechain.module.loyalty.repositories;

import com.coffeechain.models.dto.responses.loyalty.LoyaltyResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
@SuppressWarnings({"SqlResolve", "SqlNoDataSourceInspection"})
public class LoyaltyRepository {
    private final JdbcClient jdbc;

    public Optional<LoyaltyResponse.Tier> tier(Long userId) {
        return jdbc.sql("SELECT t.id, t.name, t.point_multiplier, t.benefits FROM users u JOIN membership_tiers t ON t.id = u.tier_id WHERE u.id = :u")
                .param("u", userId)
                .query((rs, n) -> new LoyaltyResponse.Tier(rs.getLong("id"), rs.getString("name"), rs.getBigDecimal("point_multiplier"), rs.getString("benefits")))
                .optional();
    }
    public long points(Long userId) {
        return jdbc.sql("SELECT COALESCE(SUM(points), 0) FROM point_transactions WHERE user_id = :u").param("u", userId).query(Long.class).single();
    }
    public long walletBalance(Long userId) {
        return jdbc.sql("SELECT balance FROM wallets WHERE user_id = :u").param("u", userId).query(Long.class).optional().orElse(0L);
    }
    public List<LoyaltyResponse.PointEntry> pointHistory(Long userId, int limit) {
        return jdbc.sql("SELECT id, type, points, order_id, created_at FROM point_transactions WHERE user_id = :u ORDER BY created_at DESC, id DESC LIMIT :l")
                .param("u", userId).param("l", limit)
                .query((rs, n) -> { long o = rs.getLong("order_id"); boolean nul = rs.wasNull();
                    return new LoyaltyResponse.PointEntry(rs.getLong("id"), rs.getString("type"), rs.getInt("points"), nul ? null : o,
                            rs.getObject("created_at", OffsetDateTime.class).toInstant()); }).list();
    }
    public List<LoyaltyResponse.WalletEntry> walletHistory(Long userId, int limit) {
        return jdbc.sql("""
                SELECT t.id, t.type, t.amount, t.balance_after, t.order_id, t.created_at
                FROM wallet_transactions t JOIN wallets w ON w.id = t.wallet_id
                WHERE w.user_id = :u ORDER BY t.created_at DESC, t.id DESC LIMIT :l""")
                .param("u", userId).param("l", limit)
                .query((rs, n) -> { long o = rs.getLong("order_id"); boolean nul = rs.wasNull();
                    return new LoyaltyResponse.WalletEntry(rs.getLong("id"), rs.getString("type"), rs.getLong("amount"), rs.getLong("balance_after"),
                            nul ? null : o, rs.getObject("created_at", OffsetDateTime.class).toInstant()); }).list();
    }
}
