package com.coffeechain.module.address.services;

import com.coffeechain.models.dto.requests.address.AddressRequest;
import com.coffeechain.models.dto.responses.address.AddressResponse;

import java.util.List;

public interface DeliveryAddressService {
    List<AddressResponse> list(Long userId);
    AddressResponse get(Long userId, Long id);
    AddressResponse create(Long userId, AddressRequest request);
    AddressResponse update(Long userId, Long id, AddressRequest request);
    void delete(Long userId, Long id);
    AddressResponse setDefault(Long userId, Long id);
}