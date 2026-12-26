package com.coffeechain.models.dto.responses.revenue;

import java.time.LocalDate;
import java.util.List;

public record RevenueResponse(LocalDate from, LocalDate to, String groupBy, Long branchId,
                              Totals totals, List<Point> series, List<BranchRow> byBranch) {
    public record Totals(long orders, long grossSales, long voucherDiscount, long shippingFee, long revenue) {}
    public record Point(String period, long orders, long grossSales, long voucherDiscount, long shippingFee, long revenue) {}
    public record BranchRow(Long branchId, String branchName, long orders, long grossSales, long voucherDiscount, long shippingFee, long revenue) {}
}

