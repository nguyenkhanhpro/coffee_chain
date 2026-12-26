package com.coffeechain.module.audit.services.impl;

import com.coffeechain.exception.BadRequestException;
import com.coffeechain.middleware.AuthPrincipal;
import com.coffeechain.models.dto.responses.audit.AuditLogResponse;
import com.coffeechain.models.enums.AuditAction;
import com.coffeechain.module.audit.repositories.AuditLogFilter;
import com.coffeechain.module.audit.repositories.AuditLogRepository;
import com.coffeechain.module.audit.services.AuditService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;

@Service
@RequiredArgsConstructor
public class AuditServiceImpl implements AuditService {
    private static final ZoneId VN_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final int MAX_PAGE_SIZE = 100;

    private final AuditLogRepository auditLogRepository;
    private final tools.jackson.databind.ObjectMapper mapper;

    @Override
    @Transactional
    public void log(String entityType, Object entityId, AuditAction action, Object oldValue, Object newValue) {
        logAs(currentActor(), entityType, entityId, action, oldValue, newValue);
    }

    @Override
    @Transactional
    public void logAs(Long actorId, String entityType, Object entityId, AuditAction action, Object oldValue, Object newValue) {
        auditLogRepository.insert(actorId, entityType, String.valueOf(entityId), action,
                json(oldValue), json(newValue));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<AuditLogResponse> search(String entityType, String entityId, Long actorId, String action,
                                         LocalDate from, LocalDate to, int page, int size) {
        validate(action, from, to);

        AuditLogFilter filter = new AuditLogFilter(entityType, entityId, actorId, action,
                startOfDay(from), startOfDay(to == null ? null : to.plusDays(1)));
        int s = Math.max(1, Math.min(size, MAX_PAGE_SIZE));
        int p = Math.max(0, page);

        long total = auditLogRepository.count(filter);
        var rows = auditLogRepository.findAll(filter, s, (long) p * s);
        return new PageImpl<>(rows, PageRequest.of(p, s), total);
    }

    private void validate(String action, LocalDate from, LocalDate to) {
        if (from != null && to != null && from.isAfter(to)) {
            throw new BadRequestException("audit.range.invalid");
        }
        if (action != null) {
            try {
                AuditAction.valueOf(action);
            } catch (IllegalArgumentException e) {
                throw new BadRequestException("audit.action.invalid");
            }
        }
    }

    private OffsetDateTime startOfDay(LocalDate date) {
        return date == null ? null : date.atStartOfDay(VN_ZONE).toOffsetDateTime();
    }

    private Long currentActor() {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        return a != null && a.getPrincipal() instanceof AuthPrincipal p ? p.id() : null;
    }

    private String json(Object v) {
        if (v == null) return null;
        return v instanceof String s ? s : mapper.writeValueAsString(v);
    }
}