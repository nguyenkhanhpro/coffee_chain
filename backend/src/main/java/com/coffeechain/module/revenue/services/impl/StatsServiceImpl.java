package com.coffeechain.module.revenue.services.impl;

import com.coffeechain.config.JsonCache;
import com.coffeechain.exception.BadRequestException;
import com.coffeechain.models.dto.responses.revenue.RevenueResponse;
import com.coffeechain.models.dto.responses.revenue.TopProductResponse;
import com.coffeechain.models.dto.responses.revenue.VoucherEffectResponse;
import com.coffeechain.module.revenue.repositories.StatsRepository;
import com.coffeechain.module.revenue.services.StatsService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.type.TypeReference;

import java.time.Duration;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;


@Service
@RequiredArgsConstructor
public class StatsServiceImpl implements StatsService {
    private static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private final StatsRepository repo;
    private final JsonCache cache;
    @Value("${app.cache.stats-ttl-seconds:60}")
    private long statsTtl;

    @Override @Transactional(readOnly = true)
    public RevenueResponse revenue(Long scope, Long branchId, LocalDate from, LocalDate to, String groupBy) {
        OffsetDateTime[] r = range(from, to);
        String unit = switch (groupBy.toUpperCase()) {
            case "DAY" -> "day";
            case "MONTH" -> "month";
            default -> throw new BadRequestException("stats.groupBy.invalid");
        };
        Long b = effective(scope, branchId);
        var series = repo.series(r[0], r[1], b, unit);
        var byBranch = b == null ? repo.byBranch(r[0], r[1]) : List.<RevenueResponse.BranchRow>of();
        long o = 0, g = 0, d = 0, s = 0;
        for (var p : series) { o += p.orders(); g += p.grossSales(); d += p.voucherDiscount(); s += p.shippingFee(); }
        return new RevenueResponse(from, to, unit.toUpperCase(), b, new RevenueResponse.Totals(o, g, d, s, g - d + s), series, byBranch);
    }

    @Override @Transactional(readOnly = true)
    public List<TopProductResponse> topProducts(Long scope, Long branchId, LocalDate from, LocalDate to, int limit, String sortBy) {
        OffsetDateTime[] r = range(from, to);
        boolean byRevenue = switch (sortBy.toUpperCase()) {
            case "QUANTITY" -> false;
            case "REVENUE" -> true;
            default -> throw new BadRequestException("stats.sortBy.invalid");
        };
        Long b = effective(scope, branchId);
        int lim = Math.max(1, Math.min(limit, 50));
        String key = "stats:top:v1:%s:%s:%s:%d:%s".formatted(b == null ? "ALL" : b, from, to, lim, byRevenue);
        return cache.get(key, Duration.ofSeconds(statsTtl), new TypeReference<List<TopProductResponse>>() {},
                () -> repo.topProducts(r[0], r[1], b, byRevenue, lim));
    }

    @Override @Transactional(readOnly = true)
    public List<VoucherEffectResponse> voucherEffectiveness(LocalDate from, LocalDate to) {
        OffsetDateTime[] r = range(from, to);
        return repo.voucherEffectiveness(r[0], r[1]);
    }

    /** scope == null: chủ chuỗi, được chọn bất kỳ chi nhánh hoặc toàn chuỗi. Ngược lại chỉ được xem chi nhánh của mình. */
    private Long effective(Long scope, Long branchId) {
        if (scope == null) return branchId;
        if (branchId != null && !branchId.equals(scope)) throw new AccessDeniedException("order.branch.forbidden");
        return scope;
    }

    private OffsetDateTime[] range(LocalDate from, LocalDate to) {
        if (to.isBefore(from) || ChronoUnit.DAYS.between(from, to) > 366) throw new BadRequestException("stats.range.invalid");
        return new OffsetDateTime[]{from.atStartOfDay(ZONE).toOffsetDateTime(), to.plusDays(1).atStartOfDay(ZONE).toOffsetDateTime()};
    }
}
