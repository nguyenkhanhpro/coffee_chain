package com.coffeechain.module.point.services.impl;

import com.coffeechain.exception.BadRequestException;
import com.coffeechain.exception.ConflictException;
import com.coffeechain.exception.ResourceNotFoundException;
import com.coffeechain.models.dto.requests.point.PointTransactionSearchRequest;
import com.coffeechain.models.dto.responses.point.PointTransactionResponse;
import com.coffeechain.models.dto.responses.point.PointsResponse;
import com.coffeechain.models.entity.PointTransaction;
import com.coffeechain.models.entity.User;
import com.coffeechain.models.enums.PointTransactionType;
import com.coffeechain.module.point.repositories.PointTransactionRepository;
import com.coffeechain.module.point.repositories.PointTransactionSpecifications;
import com.coffeechain.module.point.services.PointService;
import com.coffeechain.module.user.repositories.UserRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;      // không phải io.lettuce
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PointServiceImpl implements PointService {

    private static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    private final PointTransactionRepository txRepository;
    private final UserRepository userRepository;

    @PersistenceContext
    private EntityManager em;

    @Value("${app.points.vnd-per-point:10000}")
    private long vndPerPoint;

    @Override
    @Transactional(readOnly = true)
    public PointsResponse getPoints(Long userId) {
        User user = findUser(userId);
        BigDecimal multiplier = user.getTier() == null ? null : user.getTier().getPointMultiplier();
        return new PointsResponse(txRepository.balanceOf(userId), multiplier);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<PointTransactionResponse> searchTransactions(Long userId, PointTransactionSearchRequest req,
                                                             int page, int size) {
        findUser(userId);
        if (req.fromDate() != null && req.toDate() != null && req.fromDate().isAfter(req.toDate())) {
            throw new BadRequestException("point.date.range");
        }
        Instant from = req.fromDate() == null ? null : req.fromDate().atStartOfDay(ZONE).toInstant();
        Instant toExclusive = req.toDate() == null ? null : req.toDate().plusDays(1).atStartOfDay(ZONE).toInstant();
        var type = req.type() == null ? null : PointTransactionType.valueOf(req.type());

        Sort.Direction direction = "asc".equalsIgnoreCase(req.direction()) ? Sort.Direction.ASC : Sort.Direction.DESC;
        String sortBy = req.sortBy() == null ? "createdAt" : req.sortBy();
        Sort sort = Sort.by(direction, sortBy);
        if (!"id".equals(sortBy)) {
            sort = sort.and(Sort.by(Sort.Direction.DESC, "id"));     // thứ tự ổn định khi trùng giá trị
        }
        return txRepository
                .findAll(PointTransactionSpecifications.matching(userId, type, from, toExclusive),
                        PageRequest.of(page, size, sort))
                .map(PointTransactionResponse::from);
    }

    /** Tích điểm khi đơn hoàn thành. Mỗi đơn chỉ được tích một lần. */
    @Override
    @Transactional
    public void earn(Long userId, Long orderId, long orderAmount) {
        if (orderAmount <= 0) {
            return;
        }
        if (txRepository.existsByOrderIdAndType(orderId, PointTransactionType.EARN)) {
            throw new ConflictException("point.earn.duplicate");
        }
        User user = findUser(userId);
        BigDecimal multiplier = user.getTier() == null ? BigDecimal.ONE : user.getTier().getPointMultiplier();
        long points = BigDecimal.valueOf(orderAmount).multiply(multiplier)
                .divide(BigDecimal.valueOf(vndPerPoint), 0, RoundingMode.DOWN)
                .longValueExact();
        if (points > 0) {
            save(userId, orderId, PointTransactionType.EARN, Math.toIntExact(points));
        }
    }

    /** Trừ điểm khi đổi voucher. Khóa dòng người dùng để hai lần đổi cùng lúc không làm âm điểm. */
    @Override
    @Transactional
    public void redeem(Long userId, int points) {
        if (points <= 0) {
            throw new BadRequestException("point.amount.invalid");
        }
        lockUser(userId);
        if (txRepository.balanceOf(userId) < points) {
            throw new ConflictException("point.insufficient");
        }
        save(userId, null, PointTransactionType.REDEEM, -points);
    }

    /** Thu hồi mọi điểm đã tích hoặc đã dùng của một đơn (khi đơn bị hủy). Gọi lại nhiều lần vẫn an toàn. */
    @Override
    @Transactional
    public void revert(Long orderId) {
        if (txRepository.existsByOrderIdAndType(orderId, PointTransactionType.REVERT)) {
            return;
        }
        List<PointTransaction> list = txRepository.findByOrderIdAndTypeIn(orderId,
                List.of(PointTransactionType.EARN, PointTransactionType.REDEEM));
        int sum = list.stream().mapToInt(PointTransaction::getPoints).sum();
        if (sum != 0) {
            save(list.get(0).getUserId(), orderId, PointTransactionType.REVERT, -sum);
        }
    }

    // ---- helpers ----

    private User findUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("user.notFound", String.valueOf(userId)));
    }

    private void save(Long userId, Long orderId, PointTransactionType type, int points) {
        PointTransaction t = new PointTransaction();
        t.setUserId(userId);
        t.setOrderId(orderId);
        t.setType(type);
        t.setPoints(points);
        txRepository.save(t);
    }

    @SuppressWarnings({"SqlResolve", "SqlNoDataSourceInspection"})
    private void lockUser(Long userId) {
        em.createNativeQuery("SELECT id FROM users WHERE id = :id FOR UPDATE")
                .setParameter("id", userId).getResultList();
    }
}