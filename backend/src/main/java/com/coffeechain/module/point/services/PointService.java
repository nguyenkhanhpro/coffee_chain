package com.coffeechain.module.point.services;

import com.coffeechain.models.dto.requests.point.PointTransactionSearchRequest;
import com.coffeechain.models.dto.responses.point.PointTransactionResponse;
import com.coffeechain.models.dto.responses.point.PointsResponse;
import org.springframework.data.domain.Page;

public interface PointService {
    PointsResponse getPoints(Long userId);
    Page<PointTransactionResponse> searchTransactions(Long userId, PointTransactionSearchRequest request, int page, int size);

    // Dùng nội bộ bởi module đơn hàng và voucher
    void earn(Long userId, Long orderId, long orderAmount);
    void redeem(Long userId, int points);
    void revert(Long orderId);
}