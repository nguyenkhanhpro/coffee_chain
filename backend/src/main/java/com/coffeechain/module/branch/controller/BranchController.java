package com.coffeechain.module.branch.controller;

import com.coffeechain.models.dto.requests.branches.BranchRequest;
import com.coffeechain.models.dto.requests.branches.BranchSearchRequest;
import com.coffeechain.models.dto.responses.ApiResponse;
import com.coffeechain.models.dto.responses.branches.BranchNearbyResponse;
import com.coffeechain.models.dto.responses.branches.BranchResponse;
import com.coffeechain.models.dto.responses.branches.BranchSearchItemRespone;
import com.coffeechain.module.branch.services.BranchService;
import com.coffeechain.utils.ApiResponses;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/branches")
@RequiredArgsConstructor
public class BranchController {

    private final BranchService branchService;
    private final ApiResponses responses;

    // C01
    @GetMapping
    public ApiResponse<PagedModel<BranchResponse>> list(
            @PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return responses.ok(new PagedModel<>(branchService.list(pageable)));
    }

    // B02
    @GetMapping("/nearby")
    public ApiResponse<List<BranchNearbyResponse>> nearby(
            @RequestParam @DecimalMin(value = "-90", message = "{validation.decimalMin}") @DecimalMax(value = "90", message = "{validation.decimalMax}") double lat,
            @RequestParam @DecimalMin(value = "-180", message = "{validation.decimalMin}") @DecimalMax(value = "180", message = "{validation.decimalMax}") double lng,
            @RequestParam(defaultValue = "5") @Min(value = 1, message = "{validation.min}") @Max(value = 50, message = "{validation.max}") int limit) {
        return responses.ok(branchService.nearby(lat, lng, limit));
    }

    // Tim kiem co bo loc: filter + phan trang nam trong body
    @PostMapping("/search")
    public ApiResponse<PagedModel<BranchSearchItemRespone>> search(
            @RequestBody @Valid BranchSearchRequest request,
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "{validation.min}") int page,
            @RequestParam(defaultValue = "20") @Min(value = 1, message = "{validation.min}") @Max(value = 100, message = "{validation.max}") int size) {
        return responses.ok(new PagedModel<>(branchService.search(request, page, size)));
    }

    @GetMapping("/{id}")
    public ApiResponse<BranchResponse> get(@PathVariable Long id) {
        return responses.ok(branchService.get(id));
    }

    // C02 (TODO: chi CHU CHUOI khi them Spring Security)
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<BranchResponse> create(
            @Valid @ModelAttribute BranchRequest request,
            @RequestParam(value = "image", required = false) MultipartFile image) {
        return responses.ok("Thành công", branchService.create(request, image));
    }

    // C03 (TODO: chi CHU CHUOI)
    @PutMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<BranchResponse> update(
            @PathVariable Long id,
            @Valid @ModelAttribute BranchRequest request,
            @RequestParam(value = "image", required = false) MultipartFile image,
            @RequestParam(value = "removeImage", defaultValue = "false") boolean removeImage) {
        return responses.ok("branch.updated", branchService.update(id, request, image, removeImage));
    }

    // C04 (TODO: chi CHU CHUOI). Tra 200 kem thong bao (khong con 204) de body van co khung response
    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        branchService.delete(id);
        return responses.message("branch.deleted");
    }
}
