package com.coffeechain.module.audit.controller;

import com.coffeechain.models.dto.responses.ApiResponse;
import com.coffeechain.models.dto.responses.audit.AuditLogResponse;
import com.coffeechain.module.audit.services.AuditService;
import com.coffeechain.security.OwnerOnly;
import com.coffeechain.utils.ApiResponses;
import lombok.RequiredArgsConstructor;
import org.springframework.data.web.PagedModel;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/admin/audit-logs") @RequiredArgsConstructor
public class AuditController {
    private final AuditService audit;
    private final ApiResponses responses;

    @OwnerOnly
    @GetMapping
    public ApiResponse<PagedModel<AuditLogResponse>> search(
            @RequestParam(required = false) String entityType, @RequestParam(required = false) String entityId,
            @RequestParam(required = false) Long actorId, @RequestParam(required = false) String action,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return responses.ok(new PagedModel<>(audit.search(entityType, entityId, actorId, action, from, to, page, size)));
    }
}
