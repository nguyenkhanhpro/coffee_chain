package com.coffeechain.module.recommendation.services.impl;

import com.coffeechain.config.JsonCache;
import com.coffeechain.exception.BadRequestException;
import com.coffeechain.exception.ResourceNotFoundException;
import com.coffeechain.models.dto.responses.recommendation.RecommendationResponse;
import com.coffeechain.models.dto.responses.recommendation.RecommendationsResponse;
import com.coffeechain.module.recommendation.repositories.RecommendationRepository;
import com.coffeechain.module.recommendation.services.RecommendationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tools.jackson.core.type.TypeReference;

import java.time.Duration;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class RecommendationServiceImpl implements RecommendationService {
    private static final ZoneId VN = ZoneId.of("Asia/Ho_Chi_Minh");
    private final RecommendationRepository repo;
    private final JsonCache cache;
    @Value("${app.recommendation.cf-weight:0.6}")
    private double cfWeight;
    @Value("${app.recommendation.personal-weight:0.4}")
    private double personalWeight;
    @Value("${app.recommendation.similar-users:50}")
    private int similarUsers;
    @Value("${app.recommendation.bestseller-days:90}")
    private int bestsellerDays;
    @Value("${app.cache.recommendation-ttl-seconds:300}")
    private long recTtl;
    // Không dùng @Transactional: mỗi truy vấn tự commit, nên bắt lỗi rồi chuyển sang fallback vẫn an toàn.
    @Override
    public RecommendationsResponse forYou(Long userId, Long branchId, int limit) {
        int n = clamp(limit);
        requireBranch(branchId);
        List<RecommendationResponse> items = new ArrayList<>();
        try {
            ForYouRaw raw = cache.get("rec:foryou:v1:" + userId + ":" + similarUsers, Duration.ofSeconds(recTtl),
                    new TypeReference<ForYouRaw>() {},
                    () -> {
                        Map<Long, Long> m = repo.personalCounts(userId);
                        Map<Long, Double> c = m.isEmpty() ? Map.of() : repo.userBasedScores(userId, similarUsers);
                        return new ForYouRaw(m, c);
                    });
            Map<Long, Long> mine = raw.mine();
            if (!mine.isEmpty()) {
                Map<Long, Double> cf = repo.userBasedScores(userId, similarUsers);
                double maxCf = cf.values().stream().mapToDouble(d -> d).max().orElse(1);
                double maxMine = mine.values().stream().mapToDouble(d -> d).max().orElse(1);
                Map<Long, Double> score = new HashMap<>();
                cf.forEach((id, s) -> score.merge(id, cfWeight * s / maxCf, Double::sum));
                mine.forEach((id, c) -> score.merge(id, personalWeight * c / maxMine, Double::sum));
                rank(items, score, branchId, n, id -> mine.containsKey(id) ? "PERSONAL" : "SIMILAR_CUSTOMERS");
            }
        } catch (RuntimeException e) {
            log.warn("Gợi ý cá nhân hóa lỗi, chuyển sang món bán chạy", e);
            items.clear();
        }
        boolean personalized = !items.isEmpty();
        pad(items, n, branchId, Set.of());
        return new RecommendationsResponse(personalized ? "PERSONALIZED" : "BESTSELLER_FALLBACK", items);
    }
    /** Điểm thô của một khách (chưa lọc món đang bán). */
    public record ForYouRaw(Map<Long, Long> mine, Map<Long, Double> cf) {}

    @Override
    public RecommendationsResponse together(Long branchId, Collection<Long> productIds, int limit) {
        if (productIds == null || productIds.isEmpty())
            throw new BadRequestException("recommendation.productIds.required");
        int n = clamp(limit);
        requireBranch(branchId);
        Set<Long> cart = new LinkedHashSet<>(productIds);
        List<RecommendationResponse> items = new ArrayList<>();
        try {
            Map<Long, Double> scores = cache.get(
                    "rec:together:v1:" + cart.stream().sorted().map(String::valueOf).collect(Collectors.joining(",")),
                    Duration.ofSeconds(recTtl), new TypeReference<Map<Long, Double>>() {}, () -> repo.coOccurrence(cart));
            rank(items, scores, branchId, n, id -> "BOUGHT_TOGETHER");
        } catch (RuntimeException e) {
            log.warn("Gợi ý thường mua cùng lỗi, chuyển sang món bán chạy", e);
            items.clear();
        }
        boolean together = !items.isEmpty();
        pad(items, n, branchId, cart);
        return new RecommendationsResponse(together ? "TOGETHER" : "BESTSELLER_FALLBACK", items);
    }

    /**
     * Lọc món đang bán, sắp theo điểm giảm dần (hòa điểm thì mã món nhỏ trước), lấy tối đa n.
     */
    private void rank(List<RecommendationResponse> out, Map<Long, Double> score, Long branchId, int n,
                      Function<Long, String> reason) {
        if (score.isEmpty()) return;
        Map<Long, RecommendationRepository.ProductRow> rows = repo.available(branchId, score.keySet()).stream()
                .collect(Collectors.toMap(RecommendationRepository.ProductRow::id, r -> r));
        score.entrySet().stream()
                .filter(e -> rows.containsKey(e.getKey()))
                .sorted(Comparator.<Map.Entry<Long, Double>>comparingDouble(Map.Entry::getValue).reversed()
                        .thenComparing(Map.Entry::getKey))
                .limit(n)
                .forEach(e -> out.add(toResponse(rows.get(e.getKey()), e.getValue(), reason.apply(e.getKey()))));
    }

    /**
     * Bù món bán chạy cho đủ n: khung giờ này tại chi nhánh, cả ngày tại chi nhánh, toàn chuỗi, rồi món bất kỳ.
     */
    private void pad(List<RecommendationResponse> items, int n, Long branchId, Collection<Long> alsoExclude) {
        int hour = LocalTime.now(VN).getHour();
        int from = hour >= 5 && hour < 11 ? 5 : hour >= 11 && hour < 14 ? 11 : hour >= 14 && hour < 18 ? 14 : hour >= 18 && hour < 22 ? 18 : 22;
        int to = from == 5 ? 11 : from == 11 ? 14 : from == 14 ? 18 : from == 18 ? 22 : 5;
        for (int step = 0; step < 4 && items.size() < n; step++) {
            Set<Long> ex = new HashSet<>(alsoExclude);
            items.forEach(i -> ex.add(i.productId()));
            int need = n - items.size();
            List<RecommendationRepository.ProductRow> more = switch (step) {
                case 0 -> repo.bestsellers(branchId, branchId, from, to, bestsellerDays, ex, need);
                case 1 -> repo.bestsellers(branchId, branchId, null, null, bestsellerDays, ex, need);
                case 2 -> repo.bestsellers(branchId, null, null, null, bestsellerDays, ex, need);
                default -> repo.anyAvailable(branchId, ex, need);
            };
            more.forEach(r -> items.add(toResponse(r, 0, "BESTSELLER")));
        }
    }

    private RecommendationResponse toResponse(RecommendationRepository.ProductRow r, double score, String reason) {
        return new RecommendationResponse(r.id(), r.name(), r.categoryId(), r.basePrice(), r.price(),
                Math.round(score * 10000) / 10000.0, reason);
    }

    private void requireBranch(Long branchId) {
        if (!repo.branchActive(branchId)) throw new ResourceNotFoundException("order.branch.notFound");
    }

    private int clamp(int limit) {
        return Math.max(1, Math.min(limit, 20));
    }
}
