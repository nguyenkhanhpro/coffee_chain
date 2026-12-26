package com.coffeechain.models.dto.responses.loyalty;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record LoyaltyResponse(Tier tier, long points, long walletBalance,
                              List<PointEntry> pointHistory, List<WalletEntry> walletHistory) {
    public record Tier(Long id, String name, BigDecimal pointMultiplier, String benefits) {}
    public record PointEntry(Long id, String type, int points, Long orderId, Instant createdAt) {}
    public record WalletEntry(Long id, String type, long amount, long balanceAfter, Long orderId, Instant createdAt) {}
}
