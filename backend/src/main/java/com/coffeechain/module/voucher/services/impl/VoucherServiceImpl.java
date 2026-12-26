package com.coffeechain.module.voucher.services.impl;

import com.coffeechain.exception.BadRequestException;
import com.coffeechain.exception.ConflictException;
import com.coffeechain.exception.ResourceNotFoundException;
import com.coffeechain.models.dto.requests.voucher.IssueVoucherRequest;
import com.coffeechain.models.dto.requests.voucher.MyVoucherSearchRequest;
import com.coffeechain.models.dto.requests.voucher.VoucherRequest;
import com.coffeechain.models.dto.requests.voucher.VoucherSearchRequest;
import com.coffeechain.models.dto.responses.voucher.*;
import com.coffeechain.models.entity.voucher.UserVoucher;
import com.coffeechain.models.entity.voucher.Voucher;
import com.coffeechain.models.enums.*;
import com.coffeechain.module.audit.services.AuditService;
import com.coffeechain.module.membership.repositories.MembershipTierRepository;
import com.coffeechain.module.point.services.PointService;
import com.coffeechain.module.voucher.repositories.UserVoucherRepository;
import com.coffeechain.module.voucher.repositories.VoucherRepository;
import com.coffeechain.module.voucher.services.VoucherService;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;

@Service
@RequiredArgsConstructor
public class VoucherServiceImpl implements VoucherService {

    private final VoucherRepository vouchers;
    private final UserVoucherRepository userVouchers;
    private final MembershipTierRepository tiers;
    private final PointService points;
    private final AuditService audit;

    // ---------- OWNER ----------
    @Override @Transactional
    public VoucherResponse create(VoucherRequest r) {
        String code = r.code().trim().toUpperCase();
        if (vouchers.existsByCodeIgnoreCase(code)) throw new ConflictException("voucher.code.duplicate", code);
        Voucher v = new Voucher();
        v.setCode(code);
        v.setUsedCount(0);
        v.setActive(r.active() == null || r.active());
        fill(v, r);
        Voucher saved = vouchers.save(v);
        audit.log("VOUCHER", saved.getId(), AuditAction.CREATE, null, snapshot(saved));
        return toResponse(saved, Instant.now());
    }

    @Override @Transactional
    public VoucherResponse update(Long id, VoucherRequest r) {
        Voucher v = find(id);
        if (!v.getCode().equalsIgnoreCase(r.code().trim())) throw new BadRequestException("voucher.code.immutable");
        if (r.maxUses() < v.getUsedCount()) throw new BadRequestException("voucher.maxUses.low", v.getUsedCount());
        Map<String, Object> before = snapshot(v);
        fill(v, r);
        if (r.active() != null) v.setActive(r.active());
        audit.log("VOUCHER", id, AuditAction.UPDATE, before, snapshot(v));
        return toResponse(v, Instant.now());
    }

    @Override @Transactional
    public void delete(Long id) {
        Voucher v = find(id);
        Map<String, Object> before = snapshot(v);
        v.setActive(false);
        audit.log("VOUCHER", id, AuditAction.DELETE, before, snapshot(v));
    }

    @Override @Transactional(readOnly = true)
    public VoucherResponse get(Long id) { return toResponse(find(id), Instant.now()); }

    @Override @Transactional(readOnly = true)
    public Page<VoucherResponse> search(VoucherSearchRequest r, int page, int size) {
        Instant now = Instant.now();
        Specification<Voucher> spec = (root, q, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            if (r.searchText() != null && !r.searchText().isBlank())
                ps.add(cb.like(cb.lower(root.get("code")), "%" + r.searchText().trim().toLowerCase() + "%"));
            if (r.discountType() != null)
                ps.add(cb.equal(root.get("discountType"), DiscountType.valueOf(r.discountType())));
            if (r.active() != null) ps.add(cb.equal(root.get("active"), r.active()));
            if (r.redeemable() != null)
                ps.add(r.redeemable() ? cb.isNotNull(root.get("redeemPoints")) : cb.isNull(root.get("redeemPoints")));
            if (r.state() != null) {
                switch (VoucherState.valueOf(r.state())) {
                    case UPCOMING -> ps.add(cb.greaterThan(root.<Instant>get("startAt"), now));
                    case RUNNING -> {
                        ps.add(cb.lessThanOrEqualTo(root.<Instant>get("startAt"), now));
                        ps.add(cb.greaterThan(root.<Instant>get("endAt"), now));
                    }
                    case ENDED -> ps.add(cb.lessThanOrEqualTo(root.<Instant>get("endAt"), now));
                }
            }
            return cb.and(ps.toArray(new Predicate[0]));
        };
        return vouchers.findAll(spec, PageRequest.of(page, size, sort(r.sortBy(), r.direction(), "id", Sort.Direction.DESC)))
                .map(v -> toResponse(v, now));
    }

    @Override @Transactional
    public IssueResultResponse issue(Long voucherId, IssueVoucherRequest r) {
        Voucher v = vouchers.findByIdForUpdate(voucherId)
                .orElseThrow(() -> new ResourceNotFoundException("voucher.notFound"));
        requireUsable(v, Instant.now());
        Set<Long> ids = new LinkedHashSet<>(r.userIds());
        if (vouchers.findActiveCustomerIds(ids).size() != ids.size())
            throw new BadRequestException("voucher.issue.users.invalid");
        if (v.getMaxUses() - v.getUsedCount() < ids.size())
            throw new ConflictException("voucher.stock.insufficient");
        Map<String, Object> before = Map.of("usedCount", v.getUsedCount());
        ids.forEach(uid -> userVouchers.save(newUserVoucher(v, uid, VoucherSource.ADMIN)));
        v.setUsedCount(v.getUsedCount() + ids.size());
        audit.log("VOUCHER", voucherId, AuditAction.UPDATE, before,
                Map.of("usedCount", v.getUsedCount(), "issuedTo", ids));
        return new IssueResultResponse(ids.size(), v.getMaxUses() - v.getUsedCount());
    }

    //------ Chiến dịch ---------
    @Override @Transactional
    public IssueResultResponse issueForCampaign(Long voucherId, Long campaignId, Collection<Long> userIds) {
        Voucher v = vouchers.findByIdForUpdate(voucherId)
                .orElseThrow(() -> new ResourceNotFoundException("voucher.notFound"));
        requireUsable(v, Instant.now());
        Set<Long> ids = new LinkedHashSet<>(userIds);
        if (v.getMaxUses() - v.getUsedCount() < ids.size())
            throw new ConflictException("voucher.stock.insufficient");
        ids.forEach(uid -> {
            UserVoucher uv = newUserVoucher(v, uid, VoucherSource.CAMPAIGN);
            uv.setCampaignId(campaignId);
            userVouchers.save(uv);
        });
        v.setUsedCount(v.getUsedCount() + ids.size());
        return new IssueResultResponse(ids.size(), v.getMaxUses() - v.getUsedCount());
    }

    // ---------- Khách ----------
    @Override @Transactional(readOnly = true)
    public List<RedeemableVoucherResponse> redeemable(Long userId) {
        Instant now = Instant.now();
        Long tierId = vouchers.tierIdOf(userId);
        return vouchers.findRedeemable(now).stream()
                .map(v -> new RedeemableVoucherResponse(toResponse(v, now), tierOk(v, tierId)))
                .toList();
    }

    @Override @Transactional
    public UserVoucherResponse redeem(Long userId, Long voucherId) {
        Instant now = Instant.now();
        Voucher v = vouchers.findByIdForUpdate(voucherId)
                .orElseThrow(() -> new ResourceNotFoundException("voucher.notFound"));
        requireUsable(v, now);
        if (v.getRedeemPoints() == null) throw new BadRequestException("voucher.redeem.unavailable");
        if (v.getUsedCount() >= v.getMaxUses()) throw new ConflictException("voucher.stock.insufficient");
        if (!tierOk(v, vouchers.tierIdOf(userId))) throw new BadRequestException("voucher.redeem.tier");

        points.redeem(userId, v.getRedeemPoints());   // ném point.insufficient nếu thiếu điểm

        UserVoucher uv = userVouchers.save(newUserVoucher(v, userId, VoucherSource.REDEEM_POINTS));
        v.setUsedCount(v.getUsedCount() + 1);
        return toResponse(uv, now);
    }

    @Override @Transactional(readOnly = true)
    public Page<UserVoucherResponse> mySearch(Long userId, MyVoucherSearchRequest r, int page, int size) {
        Instant now = Instant.now();
        Specification<UserVoucher> spec = (root, q, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            ps.add(cb.equal(root.get("userId"), userId));
            if (r.status() != null) {
                Join<UserVoucher, Voucher> v = root.join("voucher");
                Predicate unused = cb.equal(root.get("status"), UserVoucherStatus.UNUSED);
                switch (UserVoucherStatus.valueOf(r.status())) {
                    case UNUSED -> ps.add(cb.and(unused, cb.greaterThan(v.<Instant>get("endAt"), now)));
                    case USED -> ps.add(cb.equal(root.get("status"), UserVoucherStatus.USED));
                    case EXPIRED -> ps.add(cb.or(
                            cb.equal(root.get("status"), UserVoucherStatus.EXPIRED),
                            cb.and(unused, cb.lessThanOrEqualTo(v.<Instant>get("endAt"), now))));
                }
            }
            return cb.and(ps.toArray(new Predicate[0]));
        };
        return userVouchers.findAll(spec, PageRequest.of(page, size,
                        sort(r.sortBy(), r.direction(), "issuedAt", Sort.Direction.DESC)))
                .map(uv -> toResponse(uv, now));
    }

    @Override @Transactional(readOnly = true)
    public UserVoucherResponse myDetail(Long userId, Long userVoucherId) {
        return toResponse(owned(userId, userVoucherId), Instant.now());
    }

    @Override @Transactional(readOnly = true)
    public DiscountPreviewResponse preview(Long userId, Long userVoucherId, long orderAmount) {
        UserVoucher uv = owned(userId, userVoucherId);
        long discount = discountFor(uv, userId, orderAmount, Instant.now());
        return new DiscountPreviewResponse(uv.getId(), orderAmount, discount, orderAmount - discount);
    }

    // ---------- Cho module đơn hàng ----------
    @Override @Transactional
    public long apply(Long userId, Long userVoucherId, long orderAmount) {
        Instant now = Instant.now();
        UserVoucher uv = owned(userId, userVoucherId);
        long discount = discountFor(uv, userId, orderAmount, now);
        uv.setStatus(UserVoucherStatus.USED);
        uv.setUsedAt(now);
        return discount;
    }

    @Override @Transactional
    public void release(Long userVoucherId) {
        userVouchers.findById(userVoucherId)
                .filter(u -> u.getStatus() == UserVoucherStatus.USED)
                .ifPresent(u -> { u.setStatus(UserVoucherStatus.UNUSED); u.setUsedAt(null); });
    }

    // ---------- helper ----------
    private Voucher find(Long id) {
        return vouchers.findById(id).orElseThrow(() -> new ResourceNotFoundException("voucher.notFound"));
    }

    private UserVoucher owned(Long userId, Long id) {
        return userVouchers.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("voucher.my.notFound"));
    }

    private void fill(Voucher v, VoucherRequest r) {
        if (r.discountType() == DiscountType.PERCENT && r.discountValue() > 100)
            throw new BadRequestException("voucher.percent.invalid");
        if (!r.endAt().isAfter(r.startAt())) throw new BadRequestException("voucher.dates.invalid");
        if (r.minTierId() != null && !tiers.existsById(r.minTierId()))
            throw new ResourceNotFoundException("tier.notFound", r.minTierId());
        v.setDiscountType(r.discountType());
        v.setDiscountValue(r.discountValue());
        v.setMinOrderValue(r.minOrderValue() == null ? 0L : r.minOrderValue());
        v.setMaxDiscount(r.discountType() == DiscountType.PERCENT ? r.maxDiscount() : null);
        v.setMinTierId(r.minTierId());
        v.setRedeemPoints(r.redeemPoints());
        v.setMaxUses(r.maxUses());
        v.setStartAt(r.startAt());
        v.setEndAt(r.endAt());
    }

    private UserVoucher newUserVoucher(Voucher v, Long userId, VoucherSource source) {
        UserVoucher uv = new UserVoucher();
        uv.setVoucher(v);
        uv.setUserId(userId);
        uv.setSource(source);
        uv.setStatus(UserVoucherStatus.UNUSED);
        return uv;
    }

    private void requireUsable(Voucher v, Instant now) {
        if (!v.getActive() || v.getStartAt().isAfter(now) || !v.getEndAt().isAfter(now))
            throw new BadRequestException("voucher.notUsable");
    }

    private Map<String, Object> snapshot(Voucher v) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("code", v.getCode());
        m.put("discountType", v.getDiscountType().name());
        m.put("discountValue", v.getDiscountValue());
        m.put("minOrderValue", v.getMinOrderValue());
        m.put("maxDiscount", v.getMaxDiscount());
        m.put("minTierId", v.getMinTierId());
        m.put("redeemPoints", v.getRedeemPoints());
        m.put("maxUses", v.getMaxUses());
        m.put("startAt", String.valueOf(v.getStartAt()));
        m.put("endAt", String.valueOf(v.getEndAt()));
        m.put("active", v.getActive());
        return m;
    }

    private boolean tierOk(Voucher v, Long userTierId) {
        if (v.getMinTierId() == null) return true;
        if (userTierId == null) return false;
        if (v.getMinTierId().equals(userTierId)) return true;
        var need = tiers.findById(v.getMinTierId()).orElse(null);
        var have = tiers.findById(userTierId).orElse(null);
        return need == null || (have != null && have.getSpendingThreshold() >= need.getSpendingThreshold());
    }

    private long discountFor(UserVoucher uv, Long userId, long amount, Instant now) {
        Voucher v = uv.getVoucher();
        if (uv.getStatus() != UserVoucherStatus.UNUSED) throw new BadRequestException("voucher.used");
        requireUsable(v, now);
        if (!tierOk(v, vouchers.tierIdOf(userId))) throw new BadRequestException("voucher.tier.required");
        if (amount < v.getMinOrderValue()) throw new BadRequestException("voucher.minOrder", v.getMinOrderValue());
        long d = v.getDiscountType() == DiscountType.PERCENT
                ? amount * v.getDiscountValue() / 100
                : v.getDiscountValue();
        if (v.getMaxDiscount() != null) d = Math.min(d, v.getMaxDiscount());
        return Math.min(d, amount);
    }

    private Sort sort(String by, String dir, String defBy, Sort.Direction defDir) {
        Sort.Direction d = dir == null ? defDir : Sort.Direction.fromString(dir);
        return Sort.by(new Sort.Order(d, by == null ? defBy : by), Sort.Order.desc("id"));
    }

    private VoucherState stateOf(Voucher v, Instant now) {
        if (v.getStartAt().isAfter(now)) return VoucherState.UPCOMING;
        if (!v.getEndAt().isAfter(now)) return VoucherState.ENDED;
        return VoucherState.RUNNING;
    }

    private VoucherResponse toResponse(Voucher v, Instant now) {
        return new VoucherResponse(v.getId(), v.getCode(), v.getDiscountType(), v.getDiscountValue(),
                v.getMinOrderValue(), v.getMaxDiscount(), v.getMinTierId(), v.getRedeemPoints(),
                v.getMaxUses(), v.getUsedCount(), v.getMaxUses() - v.getUsedCount(),
                v.getStartAt(), v.getEndAt(), v.getActive(), stateOf(v, now));
    }

    private UserVoucherResponse toResponse(UserVoucher uv, Instant now) {
        Voucher v = uv.getVoucher();
        VoucherState state = stateOf(v, now);
        UserVoucherStatus status = uv.getStatus() == UserVoucherStatus.UNUSED && state == VoucherState.ENDED
                ? UserVoucherStatus.EXPIRED : uv.getStatus();
        boolean usable = uv.getStatus() == UserVoucherStatus.UNUSED && v.getActive() && state == VoucherState.RUNNING;
        return new UserVoucherResponse(uv.getId(), uv.getSource(), status, usable,
                uv.getIssuedAt(), uv.getUsedAt(), toResponse(v, now));
    }
}