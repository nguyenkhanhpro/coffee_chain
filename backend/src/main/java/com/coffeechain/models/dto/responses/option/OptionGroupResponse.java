package com.coffeechain.models.dto.responses.option;

import com.coffeechain.models.entity.Option;
import com.coffeechain.models.entity.OptionGroup;

import java.util.List;

public record OptionGroupResponse(Long id, String name, boolean required, int maxChoices,
                                  boolean active, List<OptionResponse> options) {

    public static OptionGroupResponse from(OptionGroup g, List<Option> options) {
        return new OptionGroupResponse(g.getId(), g.getName(), g.isRequired(), g.getMaxChoices(),
                g.isActive(), options.stream().map(OptionResponse::from).toList());
    }
}