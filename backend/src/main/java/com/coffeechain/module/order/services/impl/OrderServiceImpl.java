package com.coffeechain.module.order.services.impl;

import com.coffeechain.exception.BadRequestException;
import com.coffeechain.exception.ResourceNotFoundException;
import com.coffeechain.models.dto.requests.order.CreateOrderRequest;
import com.coffeechain.models.dto.requests.order.MyOrderSearchRequest;
import com.coffeechain.models.dto.requests.order.OrderItemRequest;
import com.coffeechain.models.dto.requests.order.StaffOrderSearchRequest;
import com.coffeechain.models.dto.responses.order.*;
import com.coffeechain.models.entity.order.CustomerOrder;
import com.coffeechain.models.entity.order.OrderItem;
import com.coffeechain.models.entity.order.OrderItemOption;
import com.coffeechain.models.entity.order.OrderStatusHistory;
import com.coffeechain.models.enums.FulfillmentType;
import com.coffeechain.models.enums.OrderStatus;
import com.coffeechain.module.order.repositories.CustomerOrderRepository;
import com.coffeechain.module.order.repositories.OrderCatalogRepository;
import com.coffeechain.module.order.repositories.OrderStatusHistoryRepository;
import com.coffeechain.module.order.services.OrderService;
import com.coffeechain.module.voucher.services.VoucherService;
import com.coffeechain.module.wallet.services.WalletService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.*;
import jakarta.persistence.criteria.Predicate;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private static final ZoneId VN = ZoneId.of("Asia/Ho_Chi_Minh");

    private final CustomerOrderRepository orders;
    private final OrderStatusHistoryRepository history;
    private final OrderCatalogRepository catalog;
    private final VoucherService vouchers;
    private final WalletService wallet;

    @Value("${app.order.shipping-fee:15000}")
    private long shippingFee;

    private record LineDraft(Long productId, String productName, int quantity, long unitPrice,
                             String note, List<OrderCatalogRepository.OptionRow> options) {
        long lineTotal() {
            return (unitPrice + options.stream().mapToLong(OrderCatalogRepository.OptionRow::extraPrice).sum()) * quantity;
        }
    }

    private record Calc(Long addressId, List<LineDraft> drafts, long subtotal, long shipping,
                        long discount, long walletUsed, OrderStatus status) {
        long payable() { return subtotal + shipping - discount - walletUsed; }
    }

    // ---------- tạo đơn ----------
    @Override @Transactional(readOnly = true)
    public QuoteResponse quote(Long userId, CreateOrderRequest r) {
        Calc c = calculate(userId, r, false);
        return new QuoteResponse(c.drafts().stream().map(this::toLine).toList(), c.subtotal(), c.shipping(),
                c.discount(), c.walletUsed(), c.payable(), c.status());
    }

    @Override @Transactional
    public OrderResponse create(Long userId, CreateOrderRequest r) {
        return place(userId, userId, r);
    }

    @Override @Transactional
    public OrderResponse createByStaff(Long staffId, Long branchScope, CreateOrderRequest r) {
        if (branchScope != null && !branchScope.equals(r.branchId()))
            throw new AccessDeniedException("order.branch.forbidden");
        if (r.customerPhone() == null || r.customerPhone().isBlank())
            throw new BadRequestException("order.customerPhone.required");
        Long customerId = catalog.customerIdByPhone(r.customerPhone().trim())
                .orElseThrow(() -> new ResourceNotFoundException("order.customer.notFound"));
        return place(customerId, staffId, r);
    }

    private OrderResponse place(Long customerId, Long actorId, CreateOrderRequest r) {
        Calc c = calculate(customerId, r, true);
        Instant now = Instant.now();

        CustomerOrder o = new CustomerOrder();
        o.setUserId(customerId);
        o.setBranchId(r.branchId());
        o.setFulfillmentType(r.fulfillmentType());
        o.setAddressId(c.addressId());
        o.setSubtotal(c.subtotal());
        o.setShippingFee(c.shipping());
        o.setVoucherDiscount(c.discount());
        o.setWalletUsed(c.walletUsed());
        o.setUserVoucherId(r.userVoucherId());
        o.setStatus(c.status());
        o.setCreatedAt(now);
        if (c.status() == OrderStatus.PLACED) o.setPaidAt(now);

        for (LineDraft d : c.drafts()) {
            OrderItem i = new OrderItem();
            i.setOrder(o);
            i.setProductId(d.productId());
            i.setQuantity(d.quantity());
            i.setUnitPrice(d.unitPrice());
            i.setNote(d.note());
            d.options().forEach(op -> i.getOptions().add(new OrderItemOption(op.id(), op.extraPrice())));
            o.getItems().add(i);
        }
        orders.save(o);

        OrderStatusHistory h = new OrderStatusHistory();
        h.setOrderId(o.getId());
        h.setToStatus(o.getStatus());
        h.setChangedBy(actorId);
        history.save(h);

        // wallet_transactions.order_id có khóa ngoại nên phải trừ ví SAU khi đơn đã có id.
        // Chỉnh dòng này theo chữ ký WalletService của bạn.
        if (c.walletUsed() > 0) wallet.debit(customerId, c.walletUsed(), o.getId());

        return toResponse(o);
    }

    private Calc calculate(Long customerId, CreateOrderRequest r, boolean commit) {
        var branch = catalog.branch(r.branchId())
                .filter(OrderCatalogRepository.BranchRow::active)
                .orElseThrow(() -> new ResourceNotFoundException("order.branch.notFound"));
        if (!isOpen(branch)) throw new BadRequestException("order.branch.closed");

        Long addressId = null;
        if (r.fulfillmentType() == FulfillmentType.DELIVERY) {
            if (r.addressId() == null) throw new BadRequestException("order.address.required");
            if (!catalog.ownsAddress(r.addressId(), customerId)) throw new ResourceNotFoundException("order.address.notFound");
            addressId = r.addressId();
        }

        List<LineDraft> drafts = price(branch.id(), r.items());
        long subtotal = drafts.stream().mapToLong(LineDraft::lineTotal).sum();
        long shipping = r.fulfillmentType() == FulfillmentType.DELIVERY ? shippingFee : 0;

        long discount = 0;
        if (r.userVoucherId() != null) {
            discount = commit
                    ? vouchers.apply(customerId, r.userVoucherId(), subtotal)
                    : vouchers.preview(customerId, r.userVoucherId(), subtotal).discount();
        }

        long total = subtotal + shipping - discount;
        long walletUsed = Boolean.TRUE.equals(r.useWallet()) ? Math.min(catalog.walletBalance(customerId), total) : 0;
        OrderStatus status = total - walletUsed == 0 ? OrderStatus.PLACED : OrderStatus.PENDING_PAYMENT;
        return new Calc(addressId, drafts, subtotal, shipping, discount, walletUsed, status);
    }

    private List<LineDraft> price(Long branchId, List<OrderItemRequest> items) {
        List<LineDraft> out = new ArrayList<>();
        for (OrderItemRequest it : items) {
            var p = catalog.product(branchId, it.productId())
                    .orElseThrow(() -> new ResourceNotFoundException("order.product.notFound", it.productId()));
            // Chưa có dòng branch_products nghĩa là bán bình thường với giá gốc.
            if (!p.active() || Boolean.FALSE.equals(p.available()) || Boolean.TRUE.equals(p.soldOut()))
                throw new BadRequestException("order.product.unavailable", p.name());
            long unit = p.priceOverride() != null ? p.priceOverride() : p.basePrice();

            List<Long> optionIds = it.optionIds() == null ? List.of() : it.optionIds().stream().distinct().toList();
            var opts = optionIds.isEmpty() ? List.<OrderCatalogRepository.OptionRow>of() : catalog.options(p.id(), optionIds);
            if (opts.size() != optionIds.size()) throw new BadRequestException("order.option.invalid");

            Map<Long, Long> perGroup = opts.stream()
                    .collect(Collectors.groupingBy(OrderCatalogRepository.OptionRow::groupId, Collectors.counting()));
            for (var g : catalog.groups(p.id())) {
                long n = perGroup.getOrDefault(g.id(), 0L);
                if (g.required() && n == 0) throw new BadRequestException("order.option.required", g.name());
                if (n > g.maxChoices()) throw new BadRequestException("order.option.tooMany", g.name(), g.maxChoices());
            }
            out.add(new LineDraft(p.id(), p.name(), it.quantity(), unit, it.note(), opts));
        }
        return out;
    }

    private boolean isOpen(OrderCatalogRepository.BranchRow b) {
        if (b.openTime() == null || b.closeTime() == null) return true;
        LocalTime now = LocalTime.now(VN);
        return b.openTime().isBefore(b.closeTime())
                ? !now.isBefore(b.openTime()) && now.isBefore(b.closeTime())
                : !now.isBefore(b.openTime()) || now.isBefore(b.closeTime());   // mở qua nửa đêm
    }

    @Override @Transactional(readOnly = true)
    public OrderResponse view(Long orderId) {
        return toResponse(orders.findById(orderId).orElseThrow(() -> new ResourceNotFoundException("order.notFound")));
    }
    // ---------- đọc ----------
    @Override @Transactional(readOnly = true)
    public OrderResponse myDetail(Long userId, Long orderId) {
        return toResponse(orders.findByIdAndUserId(orderId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("order.notFound")));
    }

    @Override @Transactional(readOnly = true)
    public OrderResponse detail(Long orderId, Long branchScope) {
        CustomerOrder o = orders.findById(orderId).orElseThrow(() -> new ResourceNotFoundException("order.notFound"));
        if (branchScope != null && !branchScope.equals(o.getBranchId()))
            throw new AccessDeniedException("order.branch.forbidden");
        return toResponse(o);
    }

    @Override @Transactional(readOnly = true)
    public Page<OrderSummaryResponse> mySearch(Long userId, MyOrderSearchRequest r, int page, int size) {
        return query(userId, null, null, r.status(), null, r.fromDate(), r.toDate(), r.sortBy(), r.direction(), page, size);
    }

    @Override @Transactional(readOnly = true)
    public Page<OrderSummaryResponse> search(StaffOrderSearchRequest r, Long branchScope, int page, int size) {
        Long branch = r.branchId();
        if (branchScope != null) {
            if (branch != null && !branch.equals(branchScope)) throw new AccessDeniedException("order.branch.forbidden");
            branch = branchScope;
        }
        return query(r.userId(), branch, null, r.status(), r.fulfillmentType(), r.fromDate(), r.toDate(),
                r.sortBy(), r.direction(), page, size);
    }

    private Page<OrderSummaryResponse> query(Long userId, Long branchId, Object unused, String status, String fulfillment,
                                             LocalDate from, LocalDate to, String sortBy, String direction, int page, int size) {
        if (from != null && to != null && from.isAfter(to)) throw new BadRequestException("order.date.range");
        Specification<CustomerOrder> spec = (root, q, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            if (userId != null) ps.add(cb.equal(root.get("userId"), userId));
            if (branchId != null) ps.add(cb.equal(root.get("branchId"), branchId));
            if (status != null) ps.add(cb.equal(root.get("status"), OrderStatus.valueOf(status)));
            if (fulfillment != null) ps.add(cb.equal(root.get("fulfillmentType"), FulfillmentType.valueOf(fulfillment)));
            if (from != null) ps.add(cb.greaterThanOrEqualTo(root.<Instant>get("createdAt"), from.atStartOfDay(VN).toInstant()));
            if (to != null) ps.add(cb.lessThan(root.<Instant>get("createdAt"), to.plusDays(1).atStartOfDay(VN).toInstant()));
            return cb.and(ps.toArray(new Predicate[0]));
        };
        Sort.Direction d = direction == null ? Sort.Direction.DESC : Sort.Direction.fromString(direction);
        Sort sort = Sort.by(new Sort.Order(d, sortBy == null ? "id" : sortBy), Sort.Order.desc("id"));
        return orders.findAll(spec, PageRequest.of(page, size, sort)).map(this::toSummary);
    }

    // ---------- map ----------
    private OrderLineResponse toLine(LineDraft d) {
        var opts = d.options().stream().map(o -> new OrderOptionResponse(o.id(), o.name(), o.extraPrice())).toList();
        return new OrderLineResponse(d.productId(), d.productName(), d.quantity(), d.unitPrice(), d.note(), opts, d.lineTotal());
    }

    private OrderResponse toResponse(CustomerOrder o) {
        Set<Long> pids = o.getItems().stream().map(OrderItem::getProductId).collect(Collectors.toSet());
        Set<Long> oids = o.getItems().stream().flatMap(i -> i.getOptions().stream()).map(OrderItemOption::optionId)
                .collect(Collectors.toSet());
        Map<Long, String> pn = catalog.productNames(pids);
        Map<Long, String> on = catalog.optionNames(oids);

        List<OrderLineResponse> lines = o.getItems().stream().map(i -> {
            var opts = i.getOptions().stream()
                    .sorted(Comparator.comparing(OrderItemOption::optionId))
                    .map(x -> new OrderOptionResponse(x.optionId(), on.getOrDefault(x.optionId(), ""), x.extraPrice()))
                    .toList();
            long lineTotal = (i.getUnitPrice() + opts.stream().mapToLong(OrderOptionResponse::extraPrice).sum()) * i.getQuantity();
            return new OrderLineResponse(i.getProductId(), pn.getOrDefault(i.getProductId(), ""), i.getQuantity(),
                    i.getUnitPrice(), i.getNote(), opts, lineTotal);
        }).toList();

        return new OrderResponse(o.getId(), o.getUserId(), o.getBranchId(), o.getFulfillmentType(), o.getAddressId(),
                o.getStatus(), o.getSubtotal(), o.getShippingFee(), o.getVoucherDiscount(), o.getWalletUsed(),
                o.payable(), o.getUserVoucherId(), o.getCreatedAt(), o.getPaidAt(), o.getCompletedAt(),
                o.getCancelledAt(), lines);
    }

    private OrderSummaryResponse toSummary(CustomerOrder o) {
        return new OrderSummaryResponse(o.getId(), o.getUserId(), o.getBranchId(), o.getFulfillmentType(), o.getStatus(),
                o.getSubtotal(), o.getShippingFee(), o.getVoucherDiscount(), o.getWalletUsed(), o.payable(), o.getCreatedAt());
    }
}
