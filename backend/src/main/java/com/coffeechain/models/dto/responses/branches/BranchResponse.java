package com.coffeechain.models.dto.responses.branches;

import com.coffeechain.models.entity.Branch;

import java.time.LocalTime;

public record BranchResponse(
        Long id, String name, String address, String phone,
        Double latitude, Double longitude,
        LocalTime openTime, LocalTime closeTime,
        String imageUrl, boolean active) {

    public static BranchResponse from(Branch b) {
        return new BranchResponse(b.getId(), b.getName(), b.getAddress(), b.getPhone(),
                b.getLatitude(), b.getLongitude(), b.getOpenTime(), b.getCloseTime(),
                b.getImageUrl(), b.isActive());
    }
}