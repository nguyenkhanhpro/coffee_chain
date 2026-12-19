package com.coffeechain.module.product.controller;

import com.coffeechain.models.dto.requests.product.ProductRequest;
import com.coffeechain.models.dto.requests.product.ProductSearchRequest;
import com.coffeechain.models.dto.responses.ApiResponse;
import com.coffeechain.models.dto.responses.product.ProductDetailResponse;
import com.coffeechain.models.dto.responses.product.ProductResponse;
import com.coffeechain.module.product.services.ProductService;
import com.coffeechain.utils.ApiResponses;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;
    private final ApiResponses responses;

    // C05
    @GetMapping
    public ApiResponse<PagedModel<ProductResponse>> list(
            @PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return responses.ok(new PagedModel<>(productService.list(pageable)));
    }

    // Tim kiem co bo loc: filter nam trong body, page/size nam tren query param
    @PostMapping("/search")
    public ApiResponse<PagedModel<ProductResponse>> search(
            @RequestBody @Valid ProductSearchRequest request,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return responses.ok(new PagedModel<>(productService.search(request, page, size)));
    }

    @GetMapping("/{id}")
    public ApiResponse<ProductDetailResponse> get(@PathVariable Long id) {
        return responses.ok(productService.get(id));
    }

    // C06 (TODO: chi CHU CHUOI khi them Spring Security)
    @PreAuthorize("hasRole('OWNER')")
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<ProductDetailResponse> create(
            @Valid @ModelAttribute ProductRequest request,
            @RequestParam(value = "image", required = false) MultipartFile image) {
        return responses.ok("product.created", productService.create(request, image));
    }

    // C07 (TODO: chi CHU CHUOI)
    @PreAuthorize("hasRole('OWNER')")
    @PutMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<ProductDetailResponse> update(
            @PathVariable Long id,
            @Valid @ModelAttribute ProductRequest request,
            @RequestParam(value = "image", required = false) MultipartFile image,
            @RequestParam(value = "removeImage", defaultValue = "false") boolean removeImage) {
        return responses.ok("product.updated", productService.update(id, request, image, removeImage));
    }

    // C08 (TODO: chi CHU CHUOI)
    @PreAuthorize("hasRole('OWNER')")
    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        productService.delete(id);
        return responses.message("product.deleted");
    }
}