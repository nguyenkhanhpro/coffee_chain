package com.coffeechain.module.user.repositories;

import com.coffeechain.models.entity.User;
import com.coffeechain.utils.SearchUtils;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;
import jakarta.persistence.criteria.Predicate;

public final class UserSpecifications {
    private UserSpecifications() {}

    public static Specification<User> matching(String searchText, String role, Long branchId, Boolean active) {
        return (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (active != null) {
                p.add(cb.equal(root.get("active"), active));
            }
            if (searchText != null && !searchText.isBlank()) {
                String like = SearchUtils.likePattern(searchText);
                p.add(cb.or(
                        cb.like(cb.lower(root.get("fullName")), like, '\\'),
                        cb.like(root.get("phone"), like, '\\')));
            }
            if (role != null) {
                p.add(cb.equal(root.get("role").get("name"), role));
            }
            if (branchId != null) {
                p.add(cb.equal(root.get("branchId"), branchId));
            }
            return cb.and(p.toArray(new Predicate[0]));
        };
    }
}
