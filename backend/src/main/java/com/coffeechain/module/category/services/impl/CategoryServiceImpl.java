package com.coffeechain.module.category.services.impl;

import com.coffeechain.exception.ConflictException;
import com.coffeechain.exception.ResourceNotFoundException;
import com.coffeechain.models.dto.requests.category.CategoryRequest;
import com.coffeechain.models.dto.requests.category.CategorySearchRequest;
import com.coffeechain.models.dto.responses.category.CategoryResponse;
import com.coffeechain.models.entity.Category;
import com.coffeechain.module.category.repositories.CategoryRepository;
import com.coffeechain.module.category.repositories.CategorySpecifications;
import com.coffeechain.module.category.services.CategoryService;
import com.coffeechain.module.product.repositories.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CategoryServiceImpl implements CategoryService {

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;

    @Override
    @Transactional(readOnly = true)
    public List<CategoryResponse> list() {
        return categoryRepository.findByActiveTrueOrderByNameAsc().stream()
                .map(CategoryResponse::from).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public CategoryResponse get(Long id) {
        return CategoryResponse.from(findActive(id));
    }

    @Override
    @Transactional
    public CategoryResponse create(CategoryRequest request) {
        String name = request.name().trim();
        if (categoryRepository.existsByName(name)) {
            throw new ConflictException("category.name.duplicate", name);
        }
        Category category = new Category();
        category.setName(name);
        return CategoryResponse.from(categoryRepository.save(category));
    }

    @Override
    @Transactional
    public CategoryResponse update(Long id, CategoryRequest request) {
        Category category = findActive(id);
        String name = request.name().trim();
        if (categoryRepository.existsByNameAndIdNot(name, id)) {
            throw new ConflictException("category.name.duplicate", name);
        }
        category.setName(name);
        return CategoryResponse.from(categoryRepository.save(category));
    }

    // Xoa mem; khong cho xoa khi con san pham dang ban
    @Override
    @Transactional
    public void delete(Long id) {
        Category category = findActive(id);
        if (productRepository.existsByCategoryIdAndActiveTrue(id)) {
            throw new ConflictException("category.hasProducts", String.valueOf(id));
        }
        category.setActive(false);
        categoryRepository.save(category);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<CategoryResponse> search(CategorySearchRequest req, int page, int size) {
        Sort.Direction direction = "desc".equalsIgnoreCase(req.direction())
                ? Sort.Direction.DESC : Sort.Direction.ASC;
        String sortBy = req.sortBy() == null ? "id" : req.sortBy();
        return categoryRepository
                .findAll(CategorySpecifications.matching(req.searchText()),
                        PageRequest.of(page, size, Sort.by(direction, sortBy)))
                .map(CategoryResponse::from);
    }
    private Category findActive(Long id) {
        return categoryRepository.findByIdAndActiveTrue(id)
                .orElseThrow(() -> new ResourceNotFoundException("category.notFound", String.valueOf(id)));
    }
}