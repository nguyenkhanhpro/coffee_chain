package com.coffeechain.module.membership.services.impl;

import com.coffeechain.exception.BadRequestException;
import com.coffeechain.exception.ConflictException;
import com.coffeechain.exception.ResourceNotFoundException;
import com.coffeechain.models.dto.requests.membership.MembershipTierRequest;
import com.coffeechain.models.dto.responses.membership.MembershipTierResponse;
import com.coffeechain.models.dto.responses.membership.MyMembershipResponse;
import com.coffeechain.models.entity.MembershipTier;
import com.coffeechain.models.entity.User;
import com.coffeechain.module.membership.services.MembershipTierService;
import com.coffeechain.module.membership.repositories.MembershipTierRepository;
import com.coffeechain.module.user.repositories.UserRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class MembershipTierServiceImpl implements MembershipTierService {

    private final MembershipTierRepository tierRepository;
    private final UserRepository userRepository;

    @PersistenceContext
    private EntityManager em;

    @Override
    @Transactional(readOnly = true)
    public List<MembershipTierResponse> list() {
        return tierRepository.findAllByOrderBySpendingThresholdAsc().stream()
                .map(MembershipTierResponse::from).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public MembershipTierResponse get(Long id) {
        return MembershipTierResponse.from(findTier(id));
    }

    @Override
    @Transactional
    public MembershipTierResponse create(MembershipTierRequest r) {
        String name = r.name().trim();
        checkUnique(name, r.spendingThreshold(), null);
        MembershipTier tier = new MembershipTier();
        apply(tier, r, name);
        return MembershipTierResponse.from(tierRepository.save(tier));
    }

    @Override
    @Transactional
    public MembershipTierResponse update(Long id, MembershipTierRequest r) {
        MembershipTier tier = findTier(id);
        String name = r.name().trim();
        // hạng thấp nhất luôn có ngưỡng 0 để khách mới luôn có hạng
        if (isLowest(tier) && r.spendingThreshold() != 0) {
            throw new BadRequestException("tier.lowest.threshold");
        }
        checkUnique(name, r.spendingThreshold(), id);
        apply(tier, r, name);
        return MembershipTierResponse.from(tierRepository.save(tier));
    }

    @Override
    @Transactional
    public void delete(Long id) {
        MembershipTier tier = findTier(id);
        if (isLowest(tier)) {
            throw new BadRequestException("tier.lowest.delete");
        }
        if (userRepository.existsByTierId(id) || countVouchersUsingTier(id) > 0) {
            throw new ConflictException("tier.inUse");
        }
        tierRepository.delete(tier);
    }

    @Override
    @Transactional(readOnly = true)
    public MyMembershipResponse myMembership(Long userId) {
        User user = userRepository.findByIdAndActiveTrue(userId)
                .orElseThrow(() -> new ResourceNotFoundException("user.notFound", String.valueOf(userId)));
        long spending = totalSpending(userId);
        MembershipTier current = user.getTier();
        if (current == null) {                          // nhân viên, quản lý, chủ chuỗi không có hạng
            return new MyMembershipResponse(null, spending, null, null);
        }
        MembershipTier next = tierRepository
                .findFirstBySpendingThresholdGreaterThanOrderBySpendingThresholdAsc(current.getSpendingThreshold())
                .orElse(null);
        Long missing = next == null ? null : Math.max(0L, next.getSpendingThreshold() - spending);
        return new MyMembershipResponse(MembershipTierResponse.from(current), spending,
                next == null ? null : MembershipTierResponse.from(next), missing);
    }

    /** Chỉ lên hạng, không bao giờ xuống hạng. */
    @Override
    @Transactional
    public void recalculateTier(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("user.notFound", String.valueOf(userId)));
        long spending = totalSpending(userId);
        tierRepository.findFirstBySpendingThresholdLessThanEqualOrderBySpendingThresholdDesc(spending)
                .ifPresent(best -> {
                    long currentThreshold = user.getTier() == null ? -1 : user.getTier().getSpendingThreshold();
                    if (best.getSpendingThreshold() > currentThreshold) {
                        user.setTier(best);
                        userRepository.save(user);
                    }
                });
    }

    // ---- helpers ----

    private MembershipTier findTier(Long id) {
        return tierRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("tier.notFound", String.valueOf(id)));
    }

    private boolean isLowest(MembershipTier tier) {
        return tierRepository.findFirstByOrderBySpendingThresholdAsc()
                .map(lowest -> lowest.getId().equals(tier.getId()))
                .orElse(false);
    }

    private void checkUnique(String name, Long threshold, Long excludeId) {
        boolean nameTaken = excludeId == null
                ? tierRepository.existsByNameIgnoreCase(name)
                : tierRepository.existsByNameIgnoreCaseAndIdNot(name, excludeId);
        if (nameTaken) {
            throw new ConflictException("tier.name.duplicate", name);
        }
        boolean thresholdTaken = excludeId == null
                ? tierRepository.existsBySpendingThreshold(threshold)
                : tierRepository.existsBySpendingThresholdAndIdNot(threshold, excludeId);
        if (thresholdTaken) {
            throw new ConflictException("tier.threshold.duplicate", String.valueOf(threshold));
        }
    }

    private void apply(MembershipTier tier, MembershipTierRequest r, String name) {
        tier.setName(name);
        tier.setSpendingThreshold(r.spendingThreshold());
        tier.setPointMultiplier(r.pointMultiplier());
        String benefits = r.benefits() == null ? null : r.benefits().trim();
        tier.setBenefits(benefits == null || benefits.isEmpty() ? null : benefits);
    }

    // Tổng chi tiêu = tổng (tạm tính - giảm voucher) của các đơn đã hoàn thành.
    // Khi làm module đơn hàng, chuyển truy vấn này sang OrderRepository.
    @SuppressWarnings({"SqlResolve", "SqlNoDataSourceInspection"})
    private long totalSpending(Long userId) {
        Object r = em.createNativeQuery(
                        "SELECT COALESCE(SUM(subtotal - voucher_discount), 0) FROM orders "
                                + "WHERE user_id = :uid AND status = 'COMPLETED'")
                .setParameter("uid", userId).getSingleResult();
        return ((Number) r).longValue();
    }
    @SuppressWarnings({"SqlResolve", "SqlNoDataSourceInspection"})
    private long countVouchersUsingTier(Long tierId) {
        Object r = em.createNativeQuery("SELECT COUNT(*) FROM vouchers WHERE min_tier_id = :id")
                .setParameter("id", tierId).getSingleResult();
        return ((Number) r).longValue();
    }
}