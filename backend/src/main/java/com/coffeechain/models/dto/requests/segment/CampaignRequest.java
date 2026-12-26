package com.coffeechain.models.dto.requests.segment;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CampaignRequest(@NotBlank @Size(max = 150) String name,
                              @NotNull Long segmentGroupId, @NotNull Long voucherId, Long runId) {
}
