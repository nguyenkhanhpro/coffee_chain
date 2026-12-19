package com.coffeechain.module.category.controller;

import com.coffeechain.models.dto.requests.category.CategoryRequest;
import com.coffeechain.models.dto.requests.category.CategorySearchRequest;
import com.coffeechain.models.dto.responses.ApiResponse;
import com.coffeechain.models.dto.responses.category.CategoryResponse;
import com.coffeechain.module.category.services.CategoryService;
import com.coffeechain.utils.ApiResponses;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.data.web.PagedModel;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/categories")
@RequiredArgsConstructor
public class CategoryController {

    private final CategoryService categoryService;
    private final ApiResponses responses;

    @GetMapping
    public ApiResponse<List<CategoryResponse>> list() {
        return responses.ok(categoryService.list());
    }
    @PostMapping("/search")
    public ApiResponse<PagedModel<CategoryResponse>> search(
            @RequestBody @Valid CategorySearchRequest request,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return responses.ok(new PagedModel<>(categoryService.search(request, page, size)));
    }
    @GetMapping("/{id}")
    public ApiResponse<CategoryResponse> get(@PathVariable Long id) {
        return responses.ok(categoryService.get(id));
    }

    // TODO: chi CHU CHUOI khi them Spring Security
    @PreAuthorize("hasRole('OWNER')")
    @PostMapping
    public ApiResponse<CategoryResponse> create(@Valid @RequestBody CategoryRequest request) {
        return responses.ok("category.created", categoryService.create(request));
    }

    // TODO: chi CHU CHUOI
    @PreAuthorize("hasRole('OWNER')")
    @PutMapping("/{id}")
    public ApiResponse<CategoryResponse> update(@PathVariable Long id, @Valid @RequestBody CategoryRequest request) {
        return responses.ok("category.updated", categoryService.update(id, request));
    }

    // TODO: chi CHU CHUOI
    @PreAuthorize("hasRole('OWNER')")
    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        categoryService.delete(id);
        return responses.message("category.deleted");
    }
}