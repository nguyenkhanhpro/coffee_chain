package com.coffeechain.models.dto.responses.option;


import com.coffeechain.models.entity.Option;

public record OptionResponse(Long id, String name, Long extraPrice) {
    public static OptionResponse from(Option o) {
        return new OptionResponse(o.getId(), o.getName(), o.getExtraPrice());
    }
}
