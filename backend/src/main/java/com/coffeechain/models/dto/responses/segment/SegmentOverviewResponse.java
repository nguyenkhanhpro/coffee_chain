package com.coffeechain.models.dto.responses.segment;


import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record SegmentOverviewResponse(Run run, List<GroupStat> groups) {
    public record Run(Long id, Instant runAt, Integer nClusters, BigDecimal silhouette, BigDecimal daviesBouldin) {}
    public record GroupStat(Long groupId, String name, String description, String suggestedVoucher,
                            long customers, double avgRecency, double avgFrequency, double avgMonetary) {}
}

