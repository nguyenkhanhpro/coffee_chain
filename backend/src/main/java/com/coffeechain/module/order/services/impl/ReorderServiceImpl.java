package com.coffeechain.module.order.services.impl;

import com.coffeechain.exception.ConflictException;
import com.coffeechain.exception.ResourceNotFoundException;
import com.coffeechain.models.dto.responses.order.ReorderResponse;
import com.coffeechain.models.enums.FulfillmentType;
import com.coffeechain.module.order.repositories.ReorderRepository;
import com.coffeechain.module.order.services.ReorderService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ReorderServiceImpl implements ReorderService {
    private final ReorderRepository repo;

    @Override
    @Transactional(readOnly = true)
    public ReorderResponse reorder(Long userId, Long orderId) {
        var old = repo.findOrder(orderId, userId).orElseThrow(() -> new ResourceNotFoundException("order.notFound"));
        if (!repo.branchActive(old.branchId())) throw new ConflictException("order.reorder.branchInactive");
        Long addressId = old.addressId() != null && repo.addressActive(old.addressId(), userId) ? old.addressId() : null;

        List<ReorderResponse.Line> lines = new ArrayList<>();
        List<ReorderResponse.Skipped> skipped = new ArrayList<>();
        for (var it : repo.items(orderId)) {
            var p = repo.productState(old.branchId(), it.productId()).orElse(null);
            String why = null;
            if (p == null || !p.active()) why = "PRODUCT_INACTIVE";
            else if (!p.available()) why = "BRANCH_UNAVAILABLE";
            else if (p.soldOut()) why = "SOLD_OUT";
            List<Long> optionIds = repo.optionIds(it.id());
            long extras = 0;
            if (why == null) {
                for (Long oid : optionIds) {
                    Long extra = repo.currentExtra(it.productId(), oid);
                    if (extra == null) {
                        why = "OPTION_INVALID";
                        break;
                    }
                    extras += extra;
                }
            }
            if (why != null) {
                skipped.add(new ReorderResponse.Skipped(it.productId(), p == null ? null : p.name(), why));
                continue;
            }
            long unit = (p.priceOverride() != null ? p.priceOverride() : p.basePrice()) + extras;
            lines.add(new ReorderResponse.Line(it.productId(), p.name(), it.quantity(), it.note(), optionIds, unit));
        }
        return new ReorderResponse(old.branchId(), FulfillmentType.valueOf(old.fulfillmentType()), addressId, lines, skipped);
    }
}
