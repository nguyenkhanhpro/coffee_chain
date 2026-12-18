package com.coffeechain.module.category.services;

import com.coffeechain.models.dto.requests.category.CategoryRequest;
import com.coffeechain.models.dto.requests.category.CategorySearchRequest;
import com.coffeechain.models.dto.responses.category.CategoryResponse;
import org.springframework.data.domain.Page;

import java.util.List;

public interface CategoryService {
    List<CategoryResponse> list();
    CategoryResponse get(Long id);
    CategoryResponse create(CategoryRequest request);
    CategoryResponse update(Long id, CategoryRequest request);
    void delete(Long id);
    Page<CategoryResponse> search(CategorySearchRequest request, int page, int size);
}
