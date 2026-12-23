package com.coffeechain.models.dto.responses.address;

import com.coffeechain.models.entity.DeliveryAddress;

public record AddressResponse(Long id, String recipientName, String phone, String addressLine,
                              Double latitude, Double longitude, boolean isDefault) {
    public static AddressResponse from(DeliveryAddress a) {
        return new AddressResponse(a.getId(), a.getRecipientName(), a.getPhone(), a.getAddressLine(),
                a.getLatitude(), a.getLongitude(), a.isDefaultAddress());
    }
}