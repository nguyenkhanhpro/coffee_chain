package com.coffeechain.module.membership.controller;

import com.coffeechain.models.dto.requests.membership.MembershipTierRequest;
import com.coffeechain.models.dto.responses.ApiResponse;
import com.coffeechain.models.dto.responses.membership.MembershipTierResponse;
import com.coffeechain.module.membership.services.MembershipTierService;
import com.coffeechain.security.OwnerOnly;
import com.coffeechain.utils.ApiResponses;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/membership-tiers")
@RequiredArgsConstructor
public class MembershipTierController {

    private final MembershipTierService tierService;
    private final ApiResponses responses;

    @GetMapping
    public ApiResponse<List<MembershipTierResponse>> list() {
        return responses.ok(tierService.list());
    }

    @GetMapping("/{id}")
    public ApiResponse<MembershipTierResponse> get(@PathVariable Long id) {
        return responses.ok(tierService.get(id));
    }

    @OwnerOnly
    @PostMapping
    public ApiResponse<MembershipTierResponse> create(@Valid @RequestBody MembershipTierRequest request) {
        return responses.ok("tier.created", tierService.create(request));
    }

    @OwnerOnly
    @PutMapping("/{id}")
    public ApiResponse<MembershipTierResponse> update(@PathVariable Long id,
                                                      @Valid @RequestBody MembershipTierRequest request) {
        return responses.ok("tier.updated", tierService.update(id, request));
    }

    @OwnerOnly
    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        tierService.delete(id);
        return responses.message("tier.deleted");
    }
}