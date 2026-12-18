package com.coffeechain.models.dto.requests.option;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record OptionGroupRequest(
        @NotBlank @Size(max = 50) String name,
        Boolean required,
        @Min(1) Integer maxChoices,
        List<@Valid OptionItem> options
) {
    public record OptionItem(
            Long id,                                    // null = thêm mới
            @NotBlank @Size(max = 50) String name,
            @NotNull @Min(0) Long extraPrice
    ) {}
}