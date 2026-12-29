package com.coffeechain.module.segment.services;

import com.coffeechain.models.dto.responses.segment.SegmentCustomerResponse;
import com.coffeechain.models.dto.responses.segment.SegmentOverviewResponse;
import com.coffeechain.models.dto.responses.segment.SegmentRunResponse;
import org.springframework.data.domain.Page;

public interface SegmentService {
    SegmentOverviewResponse overview(Long runId);

    SegmentRunResponse run();


    Page<SegmentCustomerResponse> customers(Long groupId, Long runId, int page, int size);


}
