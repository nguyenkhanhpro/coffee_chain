package com.coffeechain.module.category.repositories;

import com.coffeechain.models.entity.Category;
import com.coffeechain.utils.SearchUtils;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

public final class CategorySpecifications {

    private CategorySpecifications() {}

    public static Specification<Category> matching(String searchText) {
        return (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            p.add(cb.isTrue(root.get("active")));
            if (searchText != null && !searchText.isBlank()) {
                p.add(cb.like(cb.lower(root.get("name")), SearchUtils.likePattern(searchText), '\\'));
            }
            return cb.and(p.toArray(new Predicate[0]));
        };
    }
}