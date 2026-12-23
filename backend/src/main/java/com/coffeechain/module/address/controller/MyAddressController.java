package com.coffeechain.module.address.controller;

import com.coffeechain.middleware.AuthPrincipal;
import com.coffeechain.models.dto.requests.address.AddressRequest;
import com.coffeechain.models.dto.responses.ApiResponse;
import com.coffeechain.models.dto.responses.address.AddressResponse;
import com.coffeechain.module.address.services.DeliveryAddressService;
import com.coffeechain.utils.ApiResponses;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/me/addresses")
@RequiredArgsConstructor
public class MyAddressController {

    private final DeliveryAddressService addressService;
    private final ApiResponses responses;

    @GetMapping
    public ApiResponse<List<AddressResponse>> list(@AuthenticationPrincipal AuthPrincipal actor) {
        return responses.ok(addressService.list(actor.id()));
    }

    @GetMapping("/{id}")
    public ApiResponse<AddressResponse> get(@AuthenticationPrincipal AuthPrincipal actor, @PathVariable Long id) {
        return responses.ok(addressService.get(actor.id(), id));
    }

    @PostMapping
    public ApiResponse<AddressResponse> create(@AuthenticationPrincipal AuthPrincipal actor,
                                               @Valid @RequestBody AddressRequest request) {
        return responses.ok("address.created", addressService.create(actor.id(), request));
    }

    @PutMapping("/{id}")
    public ApiResponse<AddressResponse> update(@AuthenticationPrincipal AuthPrincipal actor, @PathVariable Long id,
                                               @Valid @RequestBody AddressRequest request) {
        return responses.ok("address.updated", addressService.update(actor.id(), id, request));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@AuthenticationPrincipal AuthPrincipal actor, @PathVariable Long id) {
        addressService.delete(actor.id(), id);
        return responses.message("address.deleted");
    }

    @PutMapping("/{id}/default")
    public ApiResponse<AddressResponse> setDefault(@AuthenticationPrincipal AuthPrincipal actor, @PathVariable Long id) {
        return responses.ok("address.default.set", addressService.setDefault(actor.id(), id));
    }
}