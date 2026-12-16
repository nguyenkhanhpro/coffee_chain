package com.coffeechain.module.branch.repositories;
import com.coffeechain.models.entity.Branch;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
public class BranchSpecificationsRepository {
    private BranchSpecificationsRepository() {
    }

    /** Luon loc active = true; keyword va openAt chi ap dung khi co gia tri. */
    public static Specification<Branch> matching(String keyword, LocalTime openAt) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.isTrue(root.get("active")));

            if (keyword != null && !keyword.isBlank()) {
                String pattern = "%" + escapeLike(keyword.trim().toLowerCase()) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("name")), pattern, '\\'),
                        cb.like(cb.lower(root.get("address")), pattern, '\\'),
                        cb.like(cb.lower(root.get("phone")), pattern, '\\')));
            }

            if (openAt != null) {
                var open = root.<LocalTime>get("openTime");
                var close = root.<LocalTime>get("closeTime");

                // Gio mo cua trong ngay: open <= t < close
                Predicate sameDay = cb.and(
                        cb.lessThan(open, close),
                        cb.lessThanOrEqualTo(open, openAt),
                        cb.greaterThan(close, openAt));
                // Mo qua dem (vd 18:00 - 02:00): t >= open hoac t < close
                Predicate overnight = cb.and(
                        cb.greaterThan(open, close),
                        cb.or(cb.lessThanOrEqualTo(open, openAt), cb.greaterThan(close, openAt)));

                predicates.add(cb.isNotNull(open));
                predicates.add(cb.isNotNull(close));
                predicates.add(cb.or(sameDay, overnight));
            }

            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }

    // Thoat % _ \ de keyword khong bi hieu la ky tu dai dien
    private static String escapeLike(String s) {
        return s.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
