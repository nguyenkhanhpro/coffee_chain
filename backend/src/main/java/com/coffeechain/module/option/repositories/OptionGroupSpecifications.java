package com.coffeechain.module.option.repositories;

import com.coffeechain.models.entity.OptionGroup;
import com.coffeechain.utils.SearchUtils;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

public final class OptionGroupSpecifications {

    private OptionGroupSpecifications() {}

    public static Specification<OptionGroup> matching(String keyword, Boolean required) {
        return (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            p.add(cb.isTrue(root.get("active")));
            if (keyword != null && !keyword.isBlank()) {
                p.add(cb.like(cb.lower(root.get("name")), SearchUtils.likePattern(keyword), '\\'));
            }
            if (required != null) {
                p.add(cb.equal(root.get("required"), required));
            }
            return cb.and(p.toArray(new Predicate[0]));
        };
    }
}