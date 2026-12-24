package com.coffeechain.module.point.repositories;

import com.coffeechain.models.entity.PointTransaction;
import com.coffeechain.models.enums.PointTransactionType;
import jakarta.persistence.criteria.Predicate;          // đúng gói này, không phải java.util.function
import org.springframework.data.jpa.domain.Specification;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public final class PointTransactionSpecifications {

    private PointTransactionSpecifications() {}

    public static Specification<PointTransaction> matching(Long userId, PointTransactionType type,
                                                           Instant from, Instant toExclusive) {
        return (root, query, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            ps.add(cb.equal(root.get("userId"), userId));
            if (type != null) {
                ps.add(cb.equal(root.get("type"), type));
            }
            if (from != null) {
                ps.add(cb.greaterThanOrEqualTo(root.get("createdAt"), from));
            }
            if (toExclusive != null) {
                ps.add(cb.lessThan(root.get("createdAt"), toExclusive));
            }
            return cb.and(ps.toArray(new Predicate[0]));
        };
    }
}