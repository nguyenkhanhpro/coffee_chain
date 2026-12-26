package com.coffeechain.models.dto.responses.segment;

public record CampaignCreatedResponse(Long id, String name, Long segmentGroupId, String segmentGroupName,
                                      Long voucherId, String voucherCode, Long runId, int audienceSize, int issued) {
}
