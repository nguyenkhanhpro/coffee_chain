package com.coffeechain.module.role.controller;

import com.coffeechain.models.dto.responses.ApiResponse;
import com.coffeechain.models.dto.responses.role.RoleResponse;
import com.coffeechain.module.role.repositories.RoleRepository;
import com.coffeechain.utils.ApiResponses;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/roles")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('OWNER','MANAGER')")
public class RoleController {

    private final RoleRepository roleRepository;      // chỉ đọc, bảng cố định 4 dòng nên không cần service riêng
    private final ApiResponses responses;

    @GetMapping
    public ApiResponse<List<RoleResponse>> list() {
        return responses.ok(roleRepository.findAll(Sort.by("id")).stream().map(RoleResponse::from).toList());
    }
}
