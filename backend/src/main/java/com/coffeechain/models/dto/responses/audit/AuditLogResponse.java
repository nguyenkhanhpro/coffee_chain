package com.coffeechain.models.dto.responses.audit;

import com.coffeechain.models.enums.AuditAction;

import java.time.Instant;

public record AuditLogResponse(Long id, Long actorId, String entityType, String entityId,
                               AuditAction action, String oldValue, String newValue, Instant createdAt) {}