package com.coffeechain.module.order.services.impl;

import com.coffeechain.exception.ConflictException;
import com.coffeechain.exception.ResourceNotFoundException;
import com.coffeechain.models.dto.responses.order.OrderResponse;
import com.coffeechain.models.entity.order.CustomerOrder;
import com.coffeechain.models.entity.order.OrderStatusHistory;
import com.coffeechain.models.entity.order.Payment;
import com.coffeechain.models.enums.*;
import com.coffeechain.module.audit.services.AuditService;
import com.coffeechain.module.membership.services.MembershipTierService;
import com.coffeechain.module.order.realtime.OrderEvent;
import com.coffeechain.module.order.repositories.CustomerOrderRepository;
import com.coffeechain.module.order.repositories.OrderStatusHistoryRepository;
import com.coffeechain.module.zaloOrder.repositories.PaymentRepository;
import com.coffeechain.module.order.services.OrderLifecycleService;
import com.coffeechain.module.order.services.OrderService;
import com.coffeechain.module.point.services.PointService;
import com.coffeechain.module.voucher.services.VoucherService;
import com.coffeechain.module.wallet.services.WalletService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderLifecycleServiceImpl implements OrderLifecycleService {

    /** Thời gian khách được hủy, tính từ lúc thanh toán thành công. */
    private static final Duration CANCEL_WINDOW = Duration.ofMinutes(3);

    private static final Map<OrderStatus, Set<OrderStatus>> NEXT = Map.of(
            OrderStatus.PENDING_PAYMENT, Set.of(OrderStatus.CANCELLED),
            OrderStatus.PLACED, Set.of(OrderStatus.CONFIRMED, OrderStatus.CANCELLED, OrderStatus.UNFULFILLABLE),
            OrderStatus.CONFIRMED, Set.of(OrderStatus.PREPARING, OrderStatus.CANCELLED, OrderStatus.UNFULFILLABLE),
            OrderStatus.PREPARING, Set.of(OrderStatus.READY, OrderStatus.UNFULFILLABLE),
            OrderStatus.READY, Set.of(OrderStatus.DELIVERING, OrderStatus.COMPLETED),
            OrderStatus.DELIVERING, Set.of(OrderStatus.COMPLETED));

    private final CustomerOrderRepository orders;
    private final OrderStatusHistoryRepository history;
    private final PaymentRepository payments;
    private final OrderService orderService;
    private final VoucherService vouchers;
    private final WalletService wallet;
    private final PointService points;
    private final MembershipTierService tiers;
    private final PlatformTransactionManager txManager;
    private final AuditService audit;
    private final ApplicationEventPublisher events;

    // ---------- đổi trạng thái ----------
    @Override @Transactional
    public OrderResponse changeStatus(Long orderId, OrderStatus target, Long actorId, Long branchScope) {
        CustomerOrder o = lock(orderId);
        if (branchScope != null && !branchScope.equals(o.getBranchId()))
            throw new AccessDeniedException("order.branch.forbidden");
        // Hủy là quyền của khách; chi nhánh không làm được thì dùng UNFULFILLABLE.
        if (target == OrderStatus.CANCELLED)
            throw new ConflictException("order.status.invalid", o.getStatus(), target);
        transition(o, target, actorId);
        return orderService.view(orderId);
    }

    @Override @Transactional
    public OrderResponse cancelMine(Long userId, Long orderId) {
        CustomerOrder o = lock(orderId);
        if (!o.getUserId().equals(userId)) throw new ResourceNotFoundException("order.notFound");
        checkCancellable(o);
        transition(o, OrderStatus.CANCELLED, userId);
        return orderService.view(orderId);
    }

    /** Chưa thanh toán: hủy được. Đã thanh toán: chưa pha chế và còn trong 3 phút. */
    private void checkCancellable(CustomerOrder o) {
        OrderStatus status = o.getStatus();
        if (status == OrderStatus.PENDING_PAYMENT) return;
        if (status != OrderStatus.PLACED && status != OrderStatus.CONFIRMED)
            throw new ConflictException("order.cancel.notAllowed");
        if (o.getPaidAt() == null || Instant.now().isAfter(o.getPaidAt().plus(CANCEL_WINDOW)))
            throw new ConflictException("order.cancel.expired");
    }

    private CustomerOrder lock(Long id) {
        return orders.findByIdForUpdate(id).orElseThrow(() -> new ResourceNotFoundException("order.notFound"));
    }

    private void transition(CustomerOrder o, OrderStatus target, Long actorId) {
        OrderStatus from = o.getStatus();
        boolean pickup = o.getFulfillmentType() == FulfillmentType.PICKUP;
        boolean ok = NEXT.getOrDefault(from, Set.of()).contains(target);
        if (ok && target == OrderStatus.DELIVERING) ok = !pickup;
        if (ok && target == OrderStatus.COMPLETED) ok = pickup ? from == OrderStatus.READY : from == OrderStatus.DELIVERING;
        if (!ok) throw new ConflictException("order.status.invalid", from, target);

        o.setStatus(target);
        switch (target) {
            case CANCELLED, UNFULFILLABLE -> revert(o);
            case COMPLETED -> complete(o);
            default -> { }
        }
        record(o, from, target, actorId);
    }

    /** Trả voucher và hoàn tiền vào ví: phần ví đã trừ, cộng phần Zalo nếu đơn đã được thanh toán. */
    private void revert(CustomerOrder o) {
        o.setCancelledAt(Instant.now());
        long refund = o.getWalletUsed() + (o.getPaidAt() != null ? o.payable() : 0);
        if (o.getUserVoucherId() != null) vouchers.release(o.getUserVoucherId());
        if (refund > 0) wallet.refund(o.getUserId(), refund, o.getId());
    }

    private void complete(CustomerOrder o) {
        o.setCompletedAt(Instant.now());
        points.earn(o.getUserId(), o.getId(), o.getSubtotal() - o.getVoucherDiscount());
        tiers.recalculateTier(o.getUserId());
    }

    private void record(CustomerOrder o, OrderStatus from, OrderStatus to, Long actorId) {
        OrderStatusHistory h = new OrderStatusHistory();
        h.setOrderId(o.getId());
        h.setFromStatus(from);
        h.setToStatus(to);
        h.setChangedBy(actorId);       // null = hệ thống
        history.save(h);
        audit.logAs(actorId, "ORDER", o.getId(), AuditAction.STATUS_CHANGE, from.name(), to.name());

        // Đơn chưa thanh toán bị hủy thì chi nhánh chưa từng thấy, không cần báo
        if (!(from == OrderStatus.PENDING_PAYMENT && to == OrderStatus.CANCELLED)) {
            events.publishEvent(new OrderEvent(o.getId(), o.getBranchId(), from.name(), to.name(), Instant.now()));
        }
    }

    // ---------- thanh toán ----------
    @Override @Transactional
    public PaymentOutcome settlePayment(Long orderId, String transId, long amount, boolean success) {
        CustomerOrder o = orders.findByIdForUpdate(orderId).orElse(null);
        if (o == null) return PaymentOutcome.ORDER_NOT_FOUND;
        if (payments.existsByZaloTransactionId(transId)) return PaymentOutcome.DUPLICATE;

        if (!success) {
            savePayment(o.getId(), transId, amount, PaymentStatus.FAILED);
            return PaymentOutcome.FAILED_RECORDED;
        }
        if (amount != o.payable()) {
            // Tiền có thể đã bị trừ nhưng không khớp đơn: không tự xử lý, ghi FAILED để đối soát.
            log.warn("Zalo callback sai số tiền: order={}, nhận={}, cần={}", o.getId(), amount, o.payable());
            savePayment(o.getId(), transId, amount, PaymentStatus.FAILED);
            return PaymentOutcome.AMOUNT_MISMATCH;
        }
        savePayment(o.getId(), transId, amount, PaymentStatus.SUCCESS);

        if (o.getStatus() == OrderStatus.PENDING_PAYMENT) {
            o.setStatus(OrderStatus.PLACED);
            o.setPaidAt(Instant.now());
            record(o, OrderStatus.PENDING_PAYMENT, OrderStatus.PLACED, null);
            return PaymentOutcome.PAID;
        }
        // Đơn đã hủy hoặc đã được thanh toán trước đó: hoàn số tiền vừa nhận vào ví
        wallet.refund(o.getUserId(), amount, o.getId());
        return PaymentOutcome.REFUNDED_TO_WALLET;
    }

    @Override @Transactional
    public PaymentOutcome simulatePayment(Long orderId, String transId, boolean success) {
        CustomerOrder o = orders.findById(orderId).orElse(null);
        return o == null ? PaymentOutcome.ORDER_NOT_FOUND : settlePayment(orderId, transId, o.payable(), success);
    }

    private void savePayment(Long orderId, String transId, long amount, PaymentStatus status) {
        Payment p = new Payment();
        p.setOrderId(orderId);
        p.setZaloTransactionId(transId);
        p.setAmount(amount);
        p.setStatus(status);
        payments.save(p);
    }

    // ---------- hết hạn ----------
    @Override
    public int expirePending(Duration olderThan) {
        Instant cutoff = Instant.now().minus(olderThan);
        TransactionTemplate tx = new TransactionTemplate(txManager);
        int expired = 0;
        for (Long id : orders.findPendingIdsBefore(cutoff)) {
            try {
                Integer n = tx.execute(s -> expireOne(id, cutoff));
                expired += n == null ? 0 : n;
            } catch (RuntimeException e) {
                log.warn("Không hủy được đơn quá hạn {}", id, e);
            }
        }
        return expired;
    }

    private int expireOne(Long id, Instant cutoff) {
        CustomerOrder o = orders.findByIdForUpdate(id).orElse(null);
        if (o == null || o.getStatus() != OrderStatus.PENDING_PAYMENT || !o.getCreatedAt().isBefore(cutoff)) return 0;
        transition(o, OrderStatus.CANCELLED, null);
        return 1;
    }
}