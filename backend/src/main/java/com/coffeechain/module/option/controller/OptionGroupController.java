package com.coffeechain.module.option.controller;

import com.coffeechain.models.dto.requests.option.OptionGroupRequest;
import com.coffeechain.models.dto.requests.option.OptionGroupSearchRequest;
import com.coffeechain.models.dto.responses.ApiResponse;
import com.coffeechain.models.dto.responses.option.OptionGroupResponse;
import com.coffeechain.module.option.services.OptionGroupService;
import com.coffeechain.security.OwnerOnly;
import com.coffeechain.utils.ApiResponses;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.data.web.PagedModel;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Nhóm tùy chọn dùng chung (size, đường, đá, topping). Sản phẩm gắn nhóm qua optionGroupIds. */
@RestController
@RequestMapping("/api/option-groups")
@RequiredArgsConstructor
public class OptionGroupController {

    private final OptionGroupService optionGroupService;
    private final ApiResponses responses;

    @GetMapping
    public ApiResponse<List<OptionGroupResponse>> list() {
        return responses.ok(optionGroupService.list());
    }

    @PostMapping("/search")
    public ApiResponse<PagedModel<OptionGroupResponse>> search(
            @RequestBody @Valid OptionGroupSearchRequest request,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return responses.ok(new PagedModel<>(optionGroupService.search(request, page, size)));
    }

    @GetMapping("/{id}")
    public ApiResponse<OptionGroupResponse> get(@PathVariable Long id) {
        return responses.ok(optionGroupService.get(id));
    }

    @OwnerOnly
    @PostMapping
    public ApiResponse<OptionGroupResponse> create(@Valid @RequestBody OptionGroupRequest request) {
        return responses.ok("optionGroup.created", optionGroupService.create(request));
    }

    @OwnerOnly
    @PutMapping("/{id}")
    public ApiResponse<OptionGroupResponse> update(@PathVariable Long id,
                                                   @Valid @RequestBody OptionGroupRequest request) {
        return responses.ok("optionGroup.updated", optionGroupService.update(id, request));
    }

    @OwnerOnly
    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        optionGroupService.delete(id);
        return responses.message("optionGroup.deleted");
    }
}