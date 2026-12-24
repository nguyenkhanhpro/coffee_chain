package com.coffeechain.module.voucher.controller;

import com.coffeechain.models.dto.requests.voucher.IssueVoucherRequest;
import com.coffeechain.models.dto.requests.voucher.VoucherRequest;
import com.coffeechain.models.dto.requests.voucher.VoucherSearchRequest;
import com.coffeechain.models.dto.responses.ApiResponse;
import com.coffeechain.models.dto.responses.voucher.IssueResultResponse;
import com.coffeechain.models.dto.responses.voucher.VoucherResponse;
import com.coffeechain.module.voucher.services.VoucherService;
import com.coffeechain.security.ManagerOrAbove;
import com.coffeechain.security.OwnerOnly;
import com.coffeechain.utils.ApiResponses;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.data.web.PagedModel;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/vouchers")
@RequiredArgsConstructor
public class VoucherController {
    private final VoucherService service;
    private final ApiResponses responses;

    @OwnerOnly
    @PostMapping
    public ApiResponse<VoucherResponse> create(@Valid @RequestBody VoucherRequest r) {
        return responses.ok("voucher.created",service.create(r));
    }

    @OwnerOnly @PutMapping("/{id}")
    public ApiResponse<VoucherResponse> update(@PathVariable Long id, @Valid @RequestBody VoucherRequest r) {
        return responses.ok("voucher.updated", service.update(id, r));
    }

    @OwnerOnly @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return responses.message("voucher.deleted");
    }

    @OwnerOnly @PostMapping("/{id}/issue")
    public ApiResponse<IssueResultResponse> issue(@PathVariable Long id, @Valid @RequestBody IssueVoucherRequest r) {
        return responses.ok("voucher.issued", service.issue(id, r));
    }

    @ManagerOrAbove
    @GetMapping("/{id}")
    public ApiResponse<VoucherResponse> get(@PathVariable Long id) {
        return responses.ok(service.get(id));
    }

    @ManagerOrAbove @PostMapping("/search")
    public ApiResponse<PagedModel<VoucherResponse>> search(
            @Valid @RequestBody VoucherSearchRequest r,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return responses.ok(new PagedModel<>(service.search(r, page, size)));
    }
}
