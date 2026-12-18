package com.coffeechain.module.branch.services.impl;

import com.coffeechain.exception.BadRequestException;
import com.coffeechain.exception.ResourceNotFoundException;
import com.coffeechain.models.dto.requests.branches.BranchRequest;
import com.coffeechain.models.dto.requests.branches.BranchSearchRequest;
import com.coffeechain.models.dto.responses.branches.BranchNearbyResponse;
import com.coffeechain.models.dto.responses.branches.BranchResponse;
import com.coffeechain.models.dto.responses.branches.BranchSearchItemRespone;
import com.coffeechain.models.entity.Branch;
import com.coffeechain.module.branch.repositories.BranchRepository;
import com.coffeechain.module.branch.repositories.BranchSpecificationsRepository;
import com.coffeechain.module.branch.services.BranchService;
import com.coffeechain.module.storage.FileStorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class BranchServiceImpl implements BranchService {

    private static final double EARTH_RADIUS_KM = 6371.0;
    private static final String IMAGE_FOLDER = "branches";

    private final BranchRepository branchRepository;
    private final FileStorageService fileStorageService;

    @Override
    @Transactional(readOnly = true)
    public Page<BranchResponse> list(Pageable pageable) {
        return branchRepository.findByActiveTrue(pageable).map(BranchResponse::from);
    }

    @Override
    @Transactional(readOnly = true)
    public BranchResponse get(Long id) {
        return BranchResponse.from(findActive(id));
    }

    @Override
    @Transactional
    public BranchResponse create(BranchRequest request, MultipartFile image) {
        validateCoordinates(request);
        Branch branch = new Branch();
        apply(branch, request);
        if (hasFile(image)) {
            String url = fileStorageService.store(image, IMAGE_FOLDER);
            deleteOnRollback(url);          // DB loi thi khong de lai file mo coi
            branch.setImageUrl(url);
        }
        return BranchResponse.from(branchRepository.save(branch));
    }

    @Override
    @Transactional
    public BranchResponse update(Long id, BranchRequest request, MultipartFile image, boolean removeImage) {
        validateCoordinates(request);
        Branch branch = findActive(id);
        apply(branch, request);

        String oldUrl = branch.getImageUrl();
        if (hasFile(image)) {
            String url = fileStorageService.store(image, IMAGE_FOLDER);
            deleteOnRollback(url);
            branch.setImageUrl(url);
            deleteAfterCommit(oldUrl);      // chi xoa anh cu khi DB da commit thanh cong
        } else if (removeImage) {
            branch.setImageUrl(null);
            deleteAfterCommit(oldUrl);
        }
        return BranchResponse.from(branchRepository.save(branch));
    }

    // Xoa mem, vi orders / branch_products dang tham chieu branches
    @Override
    @Transactional
    public void delete(Long id) {
        Branch branch = findActive(id);
        branch.setActive(false);
        branchRepository.save(branch);
    }

    @Override
    @Transactional(readOnly = true)
    public List<BranchNearbyResponse> nearby(double lat, double lng, int limit) {
        return branchRepository.findAllByActiveTrue().stream()
                .filter(b -> b.getLatitude() != null && b.getLongitude() != null)
                .map(b -> new BranchNearbyResponse(
                        BranchResponse.from(b),
                        round2(haversineKm(lat, lng, b.getLatitude(), b.getLongitude()))))
                .sorted(Comparator.comparingDouble(BranchNearbyResponse::distanceKm))
                .limit(limit)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<BranchSearchItemRespone> search(BranchSearchRequest req, int page, int size) {
        boolean hasLat = req.lat() != null;
        boolean hasLng = req.lng() != null;
        if (hasLat != hasLng) {
            throw new BadRequestException("branch.search.coordinates.pair");
        }
        if (req.radiusKm() != null && !hasLat) {
            throw new BadRequestException("branch.search.radius.requires.coordinates");
        }

        var spec = BranchSpecificationsRepository.matching(req.searchText(), req.openAt());

        // Co toa do: tinh khoang cach, loc ban kinh, sap gan nhat truoc, phan trang thu cong
        if (hasLat) {
            List<BranchSearchItemRespone> items = branchRepository.findAll(spec).stream()
                    .filter(b -> b.getLatitude() != null && b.getLongitude() != null)
                    .map(b -> new BranchSearchItemRespone(
                            BranchResponse.from(b),
                            round2(haversineKm(req.lat(), req.lng(), b.getLatitude(), b.getLongitude()))))
                    .filter(i -> req.radiusKm() == null || i.distanceKm() <= req.radiusKm())
                    .sorted(Comparator.comparingDouble(BranchSearchItemRespone::distanceKm))
                    .toList();
            int from = (int) Math.min((long) page * size, items.size());
            int to = Math.min(from + size, items.size());
            return new PageImpl<>(items.subList(from, to), PageRequest.of(page, size), items.size());
        }

        // Khong co toa do: phan trang va sap xep tren DB
        Sort.Direction direction = "desc".equalsIgnoreCase(req.direction())
                ? Sort.Direction.DESC : Sort.Direction.ASC;
        String sortBy = req.sortBy() == null ? "id" : req.sortBy();
        return branchRepository.findAll(spec, PageRequest.of(page, size, Sort.by(direction, sortBy)))
                .map(b -> new BranchSearchItemRespone(BranchResponse.from(b), null));
    }

    private static boolean hasFile(MultipartFile file) {
        return file != null && !file.isEmpty();
    }

    private void deleteAfterCommit(String url) {
        if (url == null) {
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                fileStorageService.delete(url);
            }
        });
    }

    private void deleteOnRollback(String url) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status == STATUS_ROLLED_BACK) {
                    fileStorageService.delete(url);
                }
            }
        });
    }

    private Branch findActive(Long id) {
        return branchRepository.findByIdAndActiveTrue(id)
                .orElseThrow(() -> new ResourceNotFoundException("branch.notFound", String.valueOf(id)));
    }

    private void apply(Branch branch, BranchRequest r) {
        branch.setName(r.name().trim());
        branch.setAddress(r.address().trim());
        // Form-data gui o trong thanh "" thay vi null, nen chuan hoa lai
        branch.setPhone(r.phone() == null || r.phone().isBlank() ? null : r.phone().trim());
        branch.setLatitude(r.latitude());
        branch.setLongitude(r.longitude());
        branch.setOpenTime(r.openTime());
        branch.setCloseTime(r.closeTime());
    }

    // Toa do phai di cung nhau: hoac co ca hai, hoac khong co
    private void validateCoordinates(BranchRequest r) {
        if ((r.latitude() == null) != (r.longitude() == null)) {
            throw new BadRequestException("branch.coordinates.pair");
        }
    }

    private static double haversineKm(double lat1, double lng1, double lat2, double lng2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        return EARTH_RADIUS_KM * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }

    private static double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}