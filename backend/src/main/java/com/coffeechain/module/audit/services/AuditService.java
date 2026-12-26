package com.coffeechain.module.audit.services;

import com.coffeechain.models.dto.responses.audit.AuditLogResponse;
import com.coffeechain.models.enums.AuditAction;
import org.springframework.data.domain.Page;

import java.time.LocalDate;

public interface AuditService {

    /** Ghi log với người thao tác lấy từ phiên đăng nhập hiện tại (null nếu là hệ thống hoặc callback). */
    void log(String entityType, Object entityId, AuditAction action, Object oldValue, Object newValue);

    /** Ghi log với người thao tác chỉ định rõ (null = hệ thống). */
    void logAs(Long actorId, String entityType, Object entityId, AuditAction action, Object oldValue, Object newValue);

    Page<AuditLogResponse> search(String entityType, String entityId, Long actorId, String action,
                                  LocalDate from, LocalDate to, int page, int size);
}