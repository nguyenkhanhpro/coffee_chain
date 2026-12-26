package com.coffeechain.module.order.services;

import com.coffeechain.models.dto.requests.order.CreateOrderRequest;
import com.coffeechain.models.dto.requests.order.MyOrderSearchRequest;
import com.coffeechain.models.dto.requests.order.StaffOrderSearchRequest;
import com.coffeechain.models.dto.responses.order.OrderResponse;
import com.coffeechain.models.dto.responses.order.OrderSummaryResponse;
import com.coffeechain.models.dto.responses.order.QuoteResponse;
import org.springframework.data.domain.Page;

public interface OrderService {
    QuoteResponse quote(Long userId, CreateOrderRequest r);
    OrderResponse create(Long userId, CreateOrderRequest r);
    OrderResponse createByStaff(Long staffId, Long branchScope, CreateOrderRequest r);
    OrderResponse myDetail(Long userId, Long orderId);
    Page<OrderSummaryResponse> mySearch(Long userId, MyOrderSearchRequest r, int page, int size);
    OrderResponse detail(Long orderId, Long branchScope);                 // branchScope = null: xem mọi chi nhánh
    Page<OrderSummaryResponse> search(StaffOrderSearchRequest r, Long branchScope, int page, int size);
    OrderResponse view(Long orderId);
}
