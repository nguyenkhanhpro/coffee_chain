package com.coffeechain.module.option.services;

import com.coffeechain.models.dto.requests.option.OptionGroupRequest;
import com.coffeechain.models.dto.requests.option.OptionGroupSearchRequest;
import com.coffeechain.models.dto.responses.option.OptionGroupResponse;
import org.springframework.data.domain.Page;

import java.util.List;

public interface OptionGroupService {
    List<OptionGroupResponse> list();
    OptionGroupResponse get(Long id);
    OptionGroupResponse create(OptionGroupRequest request);
    OptionGroupResponse update(Long id, OptionGroupRequest request);
    void delete(Long id);
    Page<OptionGroupResponse> search(OptionGroupSearchRequest request, int page, int size);
}