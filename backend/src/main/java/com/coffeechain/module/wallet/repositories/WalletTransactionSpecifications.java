package com.coffeechain.module.wallet.repositories;

import com.coffeechain.models.entity.wallet.WalletTransaction;
import com.coffeechain.models.enums.WalletTransactionType;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

public final class WalletTransactionSpecifications {

    private WalletTransactionSpecifications() {
    }

    /** Luon loc theo vi; type va khoang thoi gian [from, toExclusive) chi ap dung khi co gia tri. */
    public static Specification<WalletTransaction> matching(
            Long walletId, WalletTransactionType type, OffsetDateTime from, OffsetDateTime toExclusive) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("walletId"), walletId));
            if (type != null) {
                predicates.add(cb.equal(root.get("type"), type));
            }
            if (from != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.<OffsetDateTime>get("createdAt"), from));
            }
            if (toExclusive != null) {
                predicates.add(cb.lessThan(root.<OffsetDateTime>get("createdAt"), toExclusive));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }
}