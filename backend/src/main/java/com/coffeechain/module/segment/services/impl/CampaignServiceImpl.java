package com.coffeechain.module.segment.services.impl;

import com.coffeechain.exception.ConflictException;
import com.coffeechain.exception.ResourceNotFoundException;
import com.coffeechain.models.dto.requests.segment.CampaignRequest;
import com.coffeechain.models.dto.responses.segment.CampaignCreatedResponse;
import com.coffeechain.models.dto.responses.segment.CampaignResponse;
import com.coffeechain.module.segment.repositories.CampaignRepository;
import com.coffeechain.module.segment.repositories.SegmentRepository;
import com.coffeechain.module.segment.services.CampaignService;
import com.coffeechain.module.voucher.services.VoucherService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CampaignServiceImpl implements CampaignService {
    private final CampaignRepository repo;
    private final SegmentRepository segments;
    private final VoucherService vouchers;

    @Override
    @Transactional
    public CampaignCreatedResponse create(Long actorId, CampaignRequest r) {
        String groupName = repo.groupName(r.segmentGroupId())
                .orElseThrow(() -> new ResourceNotFoundException("segment.group.notFound"));
        String code = repo.voucherCode(r.voucherId())
                .orElseThrow(() -> new ResourceNotFoundException("voucher.notFound"));
        Long runId = r.runId();
        if (runId == null) runId = segments.latestRunId().orElseThrow(() -> new ConflictException("segment.run.none"));
        else if (segments.run(runId).isEmpty()) throw new ResourceNotFoundException("segment.run.notFound");

        int total = (int) repo.totalInSegment(runId, r.segmentGroupId());
        List<Long> audience = repo.eligibleAudience(runId, r.segmentGroupId(), r.voucherId());
        if (audience.isEmpty()) throw new ConflictException("campaign.audience.empty");

        long id = repo.insert(r.name().trim(), r.segmentGroupId(), r.voucherId(), actorId);
        vouchers.issueForCampaign(r.voucherId(), id, audience);   // ném voucher.notUsable / voucher.stock.insufficient
        return new CampaignCreatedResponse(id, r.name().trim(), r.segmentGroupId(), groupName,
                r.voucherId(), code, runId, total, audience.size());
    }

    @Override
    @Transactional(readOnly = true)
    public List<CampaignResponse> list() {
        return repo.list(100);
    }
}
