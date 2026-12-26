package com.coffeechain.module.segment.controller;

import com.coffeechain.models.dto.responses.ApiResponse;
import com.coffeechain.models.dto.responses.segment.SegmentCustomerResponse;
import com.coffeechain.models.dto.responses.segment.SegmentOverviewResponse;
import com.coffeechain.models.dto.responses.segment.SegmentRunResponse;
import com.coffeechain.module.segment.services.SegmentService;
import com.coffeechain.security.OwnerOnly;
import com.coffeechain.utils.ApiResponses;
import lombok.RequiredArgsConstructor;
import org.springframework.data.web.PagedModel;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/segments") @RequiredArgsConstructor
public class SegmentController {
    private final SegmentService service;
    private final ApiResponses responses;

    @OwnerOnly
    @GetMapping
    public ApiResponse<SegmentOverviewResponse> overview(@RequestParam(required = false) Long runId) {
        return responses.ok(service.overview(runId));
    }

    @OwnerOnly @PostMapping("/run")
    public ApiResponse<SegmentRunResponse> run() { return responses.ok(service.run()); }

    // import org.springframework.data.web.PagedModel;
    @OwnerOnly @GetMapping("/{groupId}/customers")
    public ApiResponse<PagedModel<SegmentCustomerResponse>> customers(@PathVariable Long groupId,
                                                                      @RequestParam(required = false) Long runId,
                                                                      @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return responses.ok(new PagedModel<>(service.customers(groupId, runId, page, size)));
    }
}

