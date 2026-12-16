package com.coffeechain.module.branch.services;

import com.coffeechain.models.dto.requests.branches.BranchSearchRequest;
import com.coffeechain.models.dto.requests.branches.BranchRequest;
import com.coffeechain.models.dto.responses.branches.BranchNearbyResponse;
import com.coffeechain.models.dto.responses.branches.BranchResponse;
import com.coffeechain.models.dto.responses.branches.BranchSearchItemRespone;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface BranchService {

    /** C01: danh sach chi nhanh dang hoat dong, co phan trang. */
    Page<BranchResponse> list(Pageable pageable);

    /** Chi tiet chi nhanh; nem ResourceNotFoundException neu khong co hoac da ngung. */
    BranchResponse get(Long id);

    /** C02: tao chi nhanh, kem anh (tuy chon). */
    BranchResponse create(BranchRequest request, MultipartFile image);

    /**
     * C03: sua chi nhanh.
     * Co anh moi: thay anh cu. Khong gui anh: giu nguyen anh cu.
     * removeImage = true (va khong co anh moi): xoa anh hien tai.
     */
    BranchResponse update(Long id, BranchRequest request, MultipartFile image, boolean removeImage);

    /** C04: xoa mem (active = false). */
    void delete(Long id);

    /** B02: chi nhanh gan nhat, sap theo khoang cach. */
    List<BranchNearbyResponse> nearby(double lat, double lng, int limit);

    /** Tim kiem co bo loc (keyword, gio mo cua, toa do, ban kinh) va phan trang. */
    Page<BranchSearchItemRespone> search(BranchSearchRequest request, int page, int size);
}