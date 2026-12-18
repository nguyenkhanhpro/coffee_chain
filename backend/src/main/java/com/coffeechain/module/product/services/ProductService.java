package com.coffeechain.module.product.services;

import com.coffeechain.models.dto.requests.product.ProductRequest;
import com.coffeechain.models.dto.requests.product.ProductSearchRequest;
import com.coffeechain.models.dto.responses.product.ProductDetailResponse;
import com.coffeechain.models.dto.responses.product.ProductResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

public interface ProductService {
    Page<ProductResponse> list(Pageable pageable);

    Page<ProductResponse> search(ProductSearchRequest request, int page, int size);

    ProductDetailResponse get(Long id);

    ProductDetailResponse create(ProductRequest request, MultipartFile image);

    ProductDetailResponse update(Long id, ProductRequest request, MultipartFile image, boolean removeImage);

    void delete(Long id);
}