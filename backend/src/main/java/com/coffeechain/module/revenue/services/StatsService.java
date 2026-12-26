package com.coffeechain.module.revenue.services;

import com.coffeechain.models.dto.responses.revenue.RevenueResponse;
import com.coffeechain.models.dto.responses.revenue.TopProductResponse;
import com.coffeechain.models.dto.responses.revenue.VoucherEffectResponse;

import java.time.LocalDate;
import java.util.List;

public interface StatsService {
    RevenueResponse revenue(Long scope, Long branchId, LocalDate from, LocalDate to, String groupBy);
    List<TopProductResponse> topProducts(Long scope, Long branchId, LocalDate from, LocalDate to, int limit, String sortBy);
    List<VoucherEffectResponse> voucherEffectiveness(LocalDate from, LocalDate to);
}
