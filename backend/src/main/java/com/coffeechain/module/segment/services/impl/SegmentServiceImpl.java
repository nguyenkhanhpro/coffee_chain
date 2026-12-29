package com.coffeechain.module.segment.services.impl;

import com.coffeechain.exception.ConflictException;
import com.coffeechain.exception.ResourceNotFoundException;
import com.coffeechain.models.dto.responses.segment.SegmentCustomerResponse;
import com.coffeechain.models.dto.responses.segment.SegmentOverviewResponse;
import com.coffeechain.models.dto.responses.segment.SegmentRunResponse;
import com.coffeechain.module.segment.repositories.SegmentRepository;
import com.coffeechain.module.segment.services.SegmentService;
import com.coffeechain.utils.AiServiceClient;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class SegmentServiceImpl implements SegmentService {
    private final SegmentRepository repo;

    @Value("${app.segmentation.lapse-days:30}")
    private int lapseDays;
    @Value("${app.segmentation.churn-days:90}")
    private int churnDays;
    private final AiServiceClient ai;
    private final TransactionTemplate tx;
    @Override
    @Transactional(readOnly = true)
    public SegmentOverviewResponse overview(Long runId) {
        Long id = resolve(runId, false);
        var run = id == null ? null : repo.run(id).orElse(null);
        return new SegmentOverviewResponse(run, repo.groupStats(id));
    }

    @Override   // bỏ @Transactional khỏi run()
    public SegmentRunResponse run() {
        Optional<AiServiceClient.SegmentRun> r = ai.runSegments();
        if (r.isPresent()) {
            var run = repo.run(r.get().runId()).orElseThrow();
            return new SegmentRunResponse(run.id(), run.runAt(), r.get().customers());
        }
        return tx.execute(s -> runByRules());
    }

    private SegmentRunResponse runByRules() {
        long runId = repo.createRun();
        int n = repo.insertSegments(runId, lapseDays, churnDays);
        if (n == 0) throw new ConflictException("segment.run.noData");   // rollback: giữ lần chạy trước làm "mới nhất"
        return new SegmentRunResponse(runId, repo.run(runId).orElseThrow().runAt(), n);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<SegmentCustomerResponse> customers(Long groupId, Long runId, int page, int size) {
        if (!repo.groupExists(groupId)) throw new ResourceNotFoundException("segment.group.notFound");
        Long id = resolve(runId, true);
        int s = Math.max(1, Math.min(size, 100)), p = Math.max(0, page);
        return new PageImpl<>(repo.customers(id, groupId, s, (long) p * s), PageRequest.of(p, s), repo.countCustomers(id, groupId));
    }

    /**
     * runId = null: lần chạy mới nhất. required = true thì không có lần chạy nào là lỗi.
     */
    private Long resolve(Long runId, boolean required) {
        if (runId != null) {
            if (repo.run(runId).isEmpty()) throw new ResourceNotFoundException("segment.run.notFound");
            return runId;
        }
        Optional<Long> latest = repo.latestRunId();
        if (latest.isEmpty() && required) throw new ConflictException("segment.run.none");
        return latest.orElse(null);
    }
}
