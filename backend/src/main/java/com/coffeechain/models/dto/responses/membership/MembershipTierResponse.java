package com.coffeechain.models.dto.responses.membership;

import com.coffeechain.models.entity.MembershipTier;
import java.math.BigDecimal;

public record MembershipTierResponse(Long id, String name, Long spendingThreshold,
                                     BigDecimal pointMultiplier, String benefits) {
    public static MembershipTierResponse from(MembershipTier t) {
        return new MembershipTierResponse(t.getId(), t.getName(), t.getSpendingThreshold(),
                t.getPointMultiplier(), t.getBenefits());
    }
}