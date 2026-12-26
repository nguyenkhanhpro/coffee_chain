package com.coffeechain.models.dto.responses.segment;

import java.time.Instant;

public record SegmentRunResponse(Long runId, Instant runAt, int customers) {
}
