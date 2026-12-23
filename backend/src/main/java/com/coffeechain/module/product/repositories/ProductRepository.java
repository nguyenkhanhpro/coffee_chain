package com.coffeechain.module.product.repositories;

import com.coffeechain.models.entity.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long>, JpaSpecificationExecutor<Product> {

    // Nạp sẵn category để tránh N+1 khi trả về categoryName
    @EntityGraph(attributePaths = "category")
    Page<Product> findByActiveTrue(Pageable pageable);

    // Thực đơn chi nhánh: toàn bộ sản phẩm đang bán, nạp sẵn category
    @EntityGraph(attributePaths = "category")
    List<Product> findByActiveTrue(Sort sort);

    // Tìm kiếm/lọc động (tên, danh mục...) có phân trang, nạp sẵn category
    @EntityGraph(attributePaths = "category")
    Page<Product> findAll(Specification<Product> spec, Pageable pageable);

    Optional<Product> findByIdAndActiveTrue(Long id);

    boolean existsByCategoryIdAndActiveTrue(Long categoryId);

    boolean existsByActiveTrueAndOptionGroups_Id(Long groupId);
}