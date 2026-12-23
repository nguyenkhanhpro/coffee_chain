package com.coffeechain.models.dto.responses.menu;


import com.coffeechain.models.entity.BranchProduct;
import com.coffeechain.models.entity.Product;

/**
 * Mot mon tren thuc don cua chi nhanh. price = gia ap dung (priceOverride neu co, nguoc lai basePrice).
 * Mon chua co cau hinh rieng o chi nhanh: available = true, soldOut = false, gia goc.
 */
public record BranchMenuItemResponse(
        Long productId, String name, String description, String imageUrl,
        long basePrice, Long priceOverride, long price,
        boolean available, boolean soldOut) {

    /** branchProduct co the null (chi nhanh chua tuy chinh mon nay). */
    public static BranchMenuItemResponse of(Product p, BranchProduct branchProduct) {
        boolean available = branchProduct == null || branchProduct.isAvailable();
        boolean soldOut = branchProduct != null && branchProduct.isSoldOut();
        Long override = branchProduct == null ? null : branchProduct.getPriceOverride();
        long price = override != null ? override : p.getBasePrice();
        return new BranchMenuItemResponse(p.getId(), p.getName(), p.getDescription(), p.getImageUrl(),
                p.getBasePrice(), override, price, available, soldOut);
    }
}
