package com.coffeechain.models.dto.responses.segment;

import java.time.Instant;

public record CampaignResponse(Long id, String name, Long segmentGroupId, String segmentGroupName,
                               Long voucherId, String voucherCode, Instant createdAt, long issued, long used) {
}
