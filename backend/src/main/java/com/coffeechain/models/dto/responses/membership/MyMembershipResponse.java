package com.coffeechain.models.dto.responses.membership;

public record MyMembershipResponse(MembershipTierResponse tier, Long totalSpending,
                                   MembershipTierResponse nextTier, Long amountToNextTier) {}