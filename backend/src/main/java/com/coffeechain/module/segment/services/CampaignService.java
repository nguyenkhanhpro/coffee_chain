package com.coffeechain.module.segment.services;

import com.coffeechain.models.dto.requests.segment.CampaignRequest;
import com.coffeechain.models.dto.responses.segment.CampaignCreatedResponse;
import com.coffeechain.models.dto.responses.segment.CampaignResponse;

import java.util.List;

public interface CampaignService {
    CampaignCreatedResponse create(Long actorId, CampaignRequest r);

    List<CampaignResponse> list();
}
