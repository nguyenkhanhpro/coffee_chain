package com.coffeechain.module.audit.repositories;

import java.time.OffsetDateTime;

/** Điều kiện lọc audit log; trường null nghĩa là không lọc theo trường đó. */
public record AuditLogFilter(String entityType, String entityId, Long actorId, String action,
                             OffsetDateTime from, OffsetDateTime toExclusive) {
}