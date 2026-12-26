package com.coffeechain.module.menu.services.impl;

import com.coffeechain.exception.ResourceNotFoundException;
import com.coffeechain.models.dto.requests.menu.BranchProductRequest;
import com.coffeechain.models.dto.responses.menu.BranchMenuCategoryResponse;
import com.coffeechain.models.dto.responses.menu.BranchMenuItemResponse;
import com.coffeechain.models.dto.responses.menu.BranchMenuResponse;
import com.coffeechain.models.entity.Branch;
import com.coffeechain.models.entity.BranchProduct;
import com.coffeechain.models.entity.BranchProductId;
import com.coffeechain.models.entity.Category;
import com.coffeechain.models.entity.Product;
import com.coffeechain.models.enums.AuditAction;
import com.coffeechain.module.audit.services.AuditService;
import com.coffeechain.module.branch.repositories.BranchRepository;
import com.coffeechain.module.menu.repositories.BranchProductRepository;
import com.coffeechain.module.menu.services.BranchMenuService;
import com.coffeechain.module.product.repositories.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class BranchMenuServiceImpl implements BranchMenuService {

    private static final String AUDIT_TYPE = "BRANCH_PRODUCT";

    private final BranchRepository branchRepository;
    private final ProductRepository productRepository;
    private final BranchProductRepository branchProductRepository;
    private final AuditService audit;

    @Override
    @Transactional(readOnly = true)
    public BranchMenuResponse getMenu(Long branchId, boolean includeUnavailable) {
        Branch branch = findBranch(branchId);

        // Cau hinh rieng cua chi nhanh, tra theo productId
        Map<Long, BranchProduct> overrides = branchProductRepository.findAllByBranchId(branchId).stream()
                .collect(Collectors.toMap(bp -> bp.getId().getProductId(), Function.identity()));

        // Thuc don dung chung toan chuoi: moi san pham dang ban, sap theo danh muc roi theo ten
        List<Product> products = productRepository.findByActiveTrue(Sort.by("category.name", "name"));

        Map<Long, List<BranchMenuItemResponse>> itemsByCategory = new LinkedHashMap<>();
        Map<Long, Category> categories = new LinkedHashMap<>();
        for (Product product : products) {
            BranchMenuItemResponse item = BranchMenuItemResponse.of(product, overrides.get(product.getId()));
            if (!item.available() && !includeUnavailable) {
                continue;
            }
            Category category = product.getCategory();
            categories.putIfAbsent(category.getId(), category);
            itemsByCategory.computeIfAbsent(category.getId(), k -> new ArrayList<>()).add(item);
        }

        List<BranchMenuCategoryResponse> result = itemsByCategory.entrySet().stream()
                .map(e -> new BranchMenuCategoryResponse(e.getKey(), categories.get(e.getKey()).getName(), e.getValue()))
                .toList();
        return new BranchMenuResponse(branch.getId(), branch.getName(), result);
    }

    @Override
    @Transactional
    public BranchMenuItemResponse updateItem(Long branchId, Long productId, BranchProductRequest request) {
        Branch branch = findBranch(branchId);
        Product product = productRepository.findByIdAndActiveTrue(productId)
                .orElseThrow(() -> new ResourceNotFoundException("product.notFound", String.valueOf(productId)));

        BranchProductId id = new BranchProductId(branchId, productId);
        BranchProduct branchProduct = branchProductRepository.findById(id).orElseGet(() -> {
            BranchProduct created = new BranchProduct();
            created.setId(id);
            created.setBranch(branch);
            created.setProduct(product);
            return created;
        });

        // Chup truoc khi sua. Dong moi mang gia tri mac dinh (dang ban, con mon, gia goc)
        Map<String, Object> before = snapshot(branchId, product, branchProduct);

        branchProduct.setAvailable(request.available());
        branchProduct.setSoldOut(request.soldOut());
        branchProduct.setPriceOverride(request.priceOverride());
        branchProductRepository.save(branchProduct);

        Map<String, Object> after = snapshot(branchId, product, branchProduct);
        if (!before.equals(after)) {
            audit.log(AUDIT_TYPE, branchId + ":" + productId, AuditAction.UPDATE, before, after);
        }

        return BranchMenuItemResponse.of(product, branchProduct);
    }

    private Map<String, Object> snapshot(Long branchId, Product product, BranchProduct branchProduct) {
        BranchMenuItemResponse item = BranchMenuItemResponse.of(product, branchProduct);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("branchId", branchId);
        m.put("productId", item.productId());
        m.put("available", item.available());
        m.put("soldOut", item.soldOut());
        m.put("priceOverride", item.priceOverride());
        m.put("price", item.price());
        return m;
    }

    private Branch findBranch(Long branchId) {
        return branchRepository.findByIdAndActiveTrue(branchId)
                .orElseThrow(() -> new ResourceNotFoundException("branch.notFound", String.valueOf(branchId)));
    }
}