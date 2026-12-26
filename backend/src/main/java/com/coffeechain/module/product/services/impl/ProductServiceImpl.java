package com.coffeechain.module.product.services.impl;

import com.coffeechain.exception.BadRequestException;
import com.coffeechain.exception.ResourceNotFoundException;
import com.coffeechain.models.dto.requests.product.ProductRequest;
import com.coffeechain.models.dto.requests.product.ProductSearchRequest;
import com.coffeechain.models.dto.responses.product.ProductDetailResponse;
import com.coffeechain.models.dto.responses.product.ProductResponse;
import com.coffeechain.models.entity.Category;
import com.coffeechain.models.entity.OptionGroup;
import com.coffeechain.models.entity.Product;
import com.coffeechain.models.enums.AuditAction;
import com.coffeechain.module.audit.services.AuditService;
import com.coffeechain.module.category.repositories.CategoryRepository;
import com.coffeechain.module.option.repositories.OptionGroupRepository;
import com.coffeechain.module.product.repositories.ProductRepository;
import com.coffeechain.module.product.repositories.ProductSpecifications;
import com.coffeechain.module.product.services.ProductService;
import com.coffeechain.module.storage.FileStorageService;
import com.coffeechain.module.storage.TransactionalFileCleanup;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class ProductServiceImpl implements ProductService {

    private static final String IMAGE_FOLDER = "products";
    private static final String AUDIT_TYPE = "PRODUCT";

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final OptionGroupRepository optionGroupRepository;
    private final FileStorageService fileStorageService;
    private final AuditService audit;

    @Override
    @Transactional(readOnly = true)
    public Page<ProductResponse> list(Pageable pageable) {
        return productRepository.findByActiveTrue(pageable).map(ProductResponse::from);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ProductResponse> search(ProductSearchRequest req, int page, int size) {
        if (req.minPrice() != null && req.maxPrice() != null && req.minPrice() > req.maxPrice()) {
            throw new BadRequestException("product.search.priceRange");
        }
        Sort.Direction direction = "desc".equalsIgnoreCase(req.direction())
                ? Sort.Direction.DESC : Sort.Direction.ASC;
        String sortBy = req.sortBy() == null ? "id" : req.sortBy();

        var spec = ProductSpecifications.matching(req.searchText(), req.categoryId(), req.minPrice(), req.maxPrice());
        return productRepository.findAll(spec, PageRequest.of(page, size, Sort.by(direction, sortBy)))
                .map(ProductResponse::from);
    }

    @Override
    @Transactional(readOnly = true)
    public ProductDetailResponse get(Long id) {
        return ProductDetailResponse.from(findActive(id));
    }

    @Override
    @Transactional
    public ProductDetailResponse create(ProductRequest request, MultipartFile image) {
        Product product = new Product();
        apply(product, request);
        if (hasFile(image)) {
            String url = fileStorageService.store(image, IMAGE_FOLDER);
            TransactionalFileCleanup.deleteOnRollback(fileStorageService, url);   // DB loi thi khong de file mo coi
            product.setImageUrl(url);
        }
        Product saved = productRepository.save(product);
        audit.log(AUDIT_TYPE, saved.getId(), AuditAction.CREATE, null, snapshot(saved));
        return ProductDetailResponse.from(saved);
    }

    @Override
    @Transactional
    public ProductDetailResponse update(Long id, ProductRequest request, MultipartFile image, boolean removeImage) {
        Product product = findActive(id);
        Map<String, Object> before = snapshot(product);
        apply(product, request);

        String oldUrl = product.getImageUrl();
        if (hasFile(image)) {
            String url = fileStorageService.store(image, IMAGE_FOLDER);
            TransactionalFileCleanup.deleteOnRollback(fileStorageService, url);
            product.setImageUrl(url);
            TransactionalFileCleanup.deleteAfterCommit(fileStorageService, oldUrl);  // chi xoa anh cu khi DB da commit
        } else if (removeImage) {
            product.setImageUrl(null);
            TransactionalFileCleanup.deleteAfterCommit(fileStorageService, oldUrl);
        }
        Product saved = productRepository.save(product);
        audit.log(AUDIT_TYPE, id, AuditAction.UPDATE, before, snapshot(saved));
        return ProductDetailResponse.from(saved);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Product product = findActive(id);
        Map<String, Object> before = snapshot(product);
        product.setActive(false);
        productRepository.save(product);
        audit.log(AUDIT_TYPE, id, AuditAction.DELETE, before, snapshot(product));
    }

    private Map<String, Object> snapshot(Product p) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("categoryId", p.getCategory().getId());
        m.put("name", p.getName());
        m.put("description", p.getDescription());
        m.put("basePrice", p.getBasePrice());
        m.put("imageUrl", p.getImageUrl());
        m.put("optionGroupIds", p.getOptionGroups().stream().map(OptionGroup::getId).sorted().toList());
        m.put("active", p.isActive());
        return m;
    }

    private Product findActive(Long id) {
        return productRepository.findByIdAndActiveTrue(id)
                .orElseThrow(() -> new ResourceNotFoundException("product.notFound", String.valueOf(id)));
    }

    private void apply(Product product, ProductRequest r) {
        Category category = categoryRepository.findByIdAndActiveTrue(r.categoryId())
                .orElseThrow(() -> new BadRequestException("product.category.invalid", String.valueOf(r.categoryId())));
        product.setCategory(category);
        product.setName(r.name().trim());
        // Form-data gui o trong thanh "" thay vi null, nen chuan hoa lai
        product.setDescription(r.description() == null || r.description().isBlank() ? null : r.description().trim());
        product.setBasePrice(r.basePrice());
        product.getOptionGroups().clear();
        product.getOptionGroups().addAll(resolveGroups(r.optionGroupIds()));
    }

    private Set<OptionGroup> resolveGroups(List<Long> ids) {
        if (ids == null) {
            return new LinkedHashSet<>();
        }
        Set<Long> unique = new LinkedHashSet<>();
        ids.stream().filter(Objects::nonNull).forEach(unique::add);
        if (unique.isEmpty()) {
            return new LinkedHashSet<>();
        }
        List<OptionGroup> found = optionGroupRepository.findByIdInAndActiveTrue(unique);
        if (found.size() != unique.size()) {
            throw new BadRequestException("product.optionGroup.invalid");
        }
        return new LinkedHashSet<>(found);
    }

    private static boolean hasFile(MultipartFile file) {
        return file != null && !file.isEmpty();
    }
}