package com.coffeechain.module.membership.services;

import com.coffeechain.models.dto.requests.membership.MembershipTierRequest;
import com.coffeechain.models.dto.responses.membership.MembershipTierResponse;
import com.coffeechain.models.dto.responses.membership.MyMembershipResponse;

import java.util.List;

public interface MembershipTierService {
    List<MembershipTierResponse> list();
    MembershipTierResponse get(Long id);
    MembershipTierResponse create(MembershipTierRequest request);
    MembershipTierResponse update(Long id, MembershipTierRequest request);
    void delete(Long id);
    MyMembershipResponse myMembership(Long userId);
    void recalculateTier(Long userId);      // module đơn hàng gọi khi đơn chuyển sang COMPLETED
}