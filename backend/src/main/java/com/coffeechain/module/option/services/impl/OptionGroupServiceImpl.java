package com.coffeechain.module.option.services.impl;

import com.coffeechain.exception.BadRequestException;
import com.coffeechain.exception.ResourceNotFoundException;
import com.coffeechain.models.dto.requests.option.OptionGroupRequest;
import com.coffeechain.models.dto.requests.option.OptionGroupSearchRequest;
import com.coffeechain.models.dto.responses.option.OptionGroupResponse;
import com.coffeechain.models.entity.Option;
import com.coffeechain.models.entity.OptionGroup;
import com.coffeechain.module.option.repositories.OptionGroupRepository;
import com.coffeechain.module.option.repositories.OptionGroupSpecifications;
import com.coffeechain.module.option.repositories.OptionRepository;
import com.coffeechain.module.option.services.OptionGroupService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class OptionGroupServiceImpl implements OptionGroupService {

    private final OptionGroupRepository groupRepository;
    private final OptionRepository optionRepository;

    @Override
    @Transactional(readOnly = true)
    public List<OptionGroupResponse> list() {
        return toResponses(groupRepository.findByActiveTrueOrderByNameAsc());
    }

    @Override
    @Transactional(readOnly = true)
    public OptionGroupResponse get(Long id) {
        return toResponse(findActive(id));
    }

    @Override
    @Transactional
    public OptionGroupResponse create(OptionGroupRequest request) {
        OptionGroup group = new OptionGroup();
        applyGroup(group, request);
        groupRepository.save(group);
        syncOptions(group, request.options());
        return toResponse(group);
    }

    @Override
    @Transactional
    public OptionGroupResponse update(Long id, OptionGroupRequest request) {
        OptionGroup group = findActive(id);
        applyGroup(group, request);
        groupRepository.save(group);
        syncOptions(group, request.options());
        return toResponse(group);
    }

    // Xoa mem nhom; option giu nguyen vi order_item_options dang tham chieu
    @Override
    @Transactional
    public void delete(Long id) {
        OptionGroup group = findActive(id);
        group.setActive(false);
        groupRepository.save(group);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<OptionGroupResponse> search(OptionGroupSearchRequest req, int page, int size) {
        Sort.Direction direction = "desc".equalsIgnoreCase(req.direction())
                ? Sort.Direction.DESC : Sort.Direction.ASC;
        String sortBy = req.sortBy() == null ? "id" : req.sortBy();
        Page<OptionGroup> groups = groupRepository.findAll(
                OptionGroupSpecifications.matching(req.searchText(), req.required()),
                PageRequest.of(page, size, Sort.by(direction, sortBy)));
        Map<Long, List<Option>> byGroup = loadOptions(groups.getContent());
        return groups.map(g -> OptionGroupResponse.from(g, byGroup.getOrDefault(g.getId(), List.of())));
    }

    // Dong bo danh sach option: co id -> sua, khong id -> them, vang mat -> xoa mem
    private void syncOptions(OptionGroup group, List<OptionGroupRequest.OptionItem> items) {
        List<OptionGroupRequest.OptionItem> requested = items == null ? List.of() : items;
        int maxChoices = group.getMaxChoices();
        if (maxChoices > requested.size()) {
            throw new BadRequestException("optionGroup.maxChoices.exceed", String.valueOf(requested.size()));
        }

        Map<Long, Option> current = optionRepository.findByGroupIdAndActiveTrueOrderByIdAsc(group.getId())
                .stream().collect(Collectors.toMap(Option::getId, Function.identity()));

        Set<Long> keep = new HashSet<>();
        for (OptionGroupRequest.OptionItem item : requested) {
            Option option;
            if (item.id() == null) {
                option = new Option();
                option.setGroup(group);
            } else {
                option = current.get(item.id());
                if (option == null) {
                    throw new ResourceNotFoundException("option.notFound", String.valueOf(item.id()));
                }
                keep.add(item.id());
            }
            option.setName(item.name().trim());
            option.setExtraPrice(item.extraPrice());
            optionRepository.save(option);
        }
        current.values().stream()
                .filter(o -> !keep.contains(o.getId()))
                .forEach(o -> {
                    o.setActive(false);
                    optionRepository.save(o);
                });
    }

    private OptionGroup findActive(Long id) {
        return groupRepository.findByIdAndActiveTrue(id)
                .orElseThrow(() -> new ResourceNotFoundException("optionGroup.notFound", String.valueOf(id)));
    }

    private void applyGroup(OptionGroup g, OptionGroupRequest r) {
        g.setName(r.name().trim());
        g.setRequired(r.required() != null && r.required());
        g.setMaxChoices(r.maxChoices() == null ? 1 : r.maxChoices());
    }

    private OptionGroupResponse toResponse(OptionGroup g) {
        return OptionGroupResponse.from(g, optionRepository.findByGroupIdAndActiveTrueOrderByIdAsc(g.getId()));
    }

    private List<OptionGroupResponse> toResponses(List<OptionGroup> groups) {
        Map<Long, List<Option>> byGroup = loadOptions(groups);
        return groups.stream()
                .map(g -> OptionGroupResponse.from(g, byGroup.getOrDefault(g.getId(), List.of())))
                .toList();
    }

    // 1 truy van cho tat ca nhom, tranh N+1
    private Map<Long, List<Option>> loadOptions(List<OptionGroup> groups) {
        if (groups.isEmpty()) {
            return Map.of();
        }
        List<Long> ids = groups.stream().map(OptionGroup::getId).toList();
        return optionRepository.findByGroupIdInAndActiveTrueOrderByIdAsc(ids).stream()
                .collect(Collectors.groupingBy(o -> o.getGroup().getId()));
    }
}