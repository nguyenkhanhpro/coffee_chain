package com.coffeechain.module.menu.services;

import com.coffeechain.models.dto.requests.menu.BranchProductRequest;
import com.coffeechain.models.dto.responses.menu.BranchMenuItemResponse;
import com.coffeechain.models.dto.responses.menu.BranchMenuResponse;

public interface BranchMenuService {

    /**
     * B03: thuc don cua chi nhanh, nhom theo danh muc. Moi mon co gia ap dung va trang thai ban/het.
     * Mac dinh an cac mon chi nhanh da tat (available = false); includeUnavailable = true de man hinh
     * quan ly nhin thay tat ca va bat lai duoc.
     */
    BranchMenuResponse getMenu(Long branchId, boolean includeUnavailable);

    /** B04: dat trang thai mon tai chi nhanh (bat/tat, het mon, gia rieng). Tao dong branch_products neu chua co. */
    BranchMenuItemResponse updateItem(Long branchId, Long productId, BranchProductRequest request);
}