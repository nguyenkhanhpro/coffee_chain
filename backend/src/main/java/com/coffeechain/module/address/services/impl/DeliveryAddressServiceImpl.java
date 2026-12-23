package com.coffeechain.module.address.services.impl;

import com.coffeechain.exception.BadRequestException;
import com.coffeechain.exception.ConflictException;
import com.coffeechain.exception.ResourceNotFoundException;
import com.coffeechain.models.dto.requests.address.AddressRequest;
import com.coffeechain.models.dto.responses.address.AddressResponse;
import com.coffeechain.models.entity.DeliveryAddress;
import com.coffeechain.module.address.repositories.DeliveryAddressRepository;
import com.coffeechain.module.address.services.DeliveryAddressService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class DeliveryAddressServiceImpl implements DeliveryAddressService {

    private static final int MAX_ADDRESSES = 10;

    private final DeliveryAddressRepository repo;

    @Override
    @Transactional(readOnly = true)
    public List<AddressResponse> list(Long userId) {
        return repo.findByUserIdAndActiveTrueOrderByDefaultAddressDescIdAsc(userId).stream()
                .map(AddressResponse::from).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public AddressResponse get(Long userId, Long id) {
        return AddressResponse.from(findOwned(userId, id));
    }

    @Override
    @Transactional
    public AddressResponse create(Long userId, AddressRequest r) {
        checkCoordinates(r);
        String line = r.addressLine().trim();
        if (repo.existsByUserIdAndActiveTrueAndAddressLineIgnoreCase(userId, line)) {
            throw new ConflictException("address.duplicate");
        }
        long count = repo.countByUserIdAndActiveTrue(userId);
        if (count >= MAX_ADDRESSES) {
            throw new BadRequestException("address.limit");
        }
        // Đã từng có địa chỉ này và đã xóa mềm: bật lại bản ghi cũ thay vì tạo dòng mới
        DeliveryAddress a = repo
                .findFirstByUserIdAndActiveFalseAndAddressLineIgnoreCaseOrderByIdAsc(userId, line)
                .orElseGet(DeliveryAddress::new);
        a.setUserId(userId);
        apply(a, r, line);
        a.setActive(true);
        a.setDefaultAddress(false);
        if (count == 0 || Boolean.TRUE.equals(r.makeDefault())) {      // địa chỉ đầu tiên luôn là mặc định
            promote(userId, a);
        }
        return AddressResponse.from(repo.save(a));
    }

    @Override
    @Transactional
    public AddressResponse update(Long userId, Long id, AddressRequest r) {
        checkCoordinates(r);
        DeliveryAddress a = findOwned(userId, id);
        String line = r.addressLine().trim();
        if (repo.existsByUserIdAndActiveTrueAndAddressLineIgnoreCaseAndIdNot(userId, line, id)) {
            throw new ConflictException("address.duplicate");
        }
        apply(a, r, line);
        if (Boolean.TRUE.equals(r.makeDefault()) && !a.isDefaultAddress()) {
            promote(userId, a);
        }
        return AddressResponse.from(repo.save(a));
    }

    @Override
    @Transactional
    public void delete(Long userId, Long id) {
        DeliveryAddress a = findOwned(userId, id);
        boolean wasDefault = a.isDefaultAddress();
        a.setActive(false);                      // xóa mềm
        a.setDefaultAddress(false);
        repo.saveAndFlush(a);
        if (wasDefault) {                        // địa chỉ cũ nhất còn lại thành mặc định
            repo.findFirstByUserIdAndActiveTrueOrderByIdAsc(userId)
                    .ifPresent(next -> next.setDefaultAddress(true));
        }
    }

    @Override
    @Transactional
    public AddressResponse setDefault(Long userId, Long id) {
        DeliveryAddress a = findOwned(userId, id);
        if (!a.isDefaultAddress()) {
            promote(userId, a);
        }
        return AddressResponse.from(repo.save(a));
    }

    // ---- helpers ----

    private DeliveryAddress findOwned(Long userId, Long id) {
        // Địa chỉ của người khác hoặc đã xóa đều trả 404, không lộ việc nó có tồn tại
        return repo.findByIdAndUserIdAndActiveTrue(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("address.notFound", String.valueOf(id)));
    }

    private void apply(DeliveryAddress a, AddressRequest r, String line) {
        a.setRecipientName(r.recipientName().trim());
        a.setPhone(r.phone().trim());
        a.setAddressLine(line);
        a.setLatitude(r.latitude());
        a.setLongitude(r.longitude());
    }

    private void checkCoordinates(AddressRequest r) {
        if ((r.latitude() == null) != (r.longitude() == null)) {
            throw new BadRequestException("address.coordinates.pair");
        }
    }

    // Gỡ cờ mặc định cũ và flush trước, rồi mới đặt cờ mới.
    // DB có unique index (user_id) WHERE is_default AND active nên không được có 2 mặc định cùng lúc.
    private void promote(Long userId, DeliveryAddress target) {
        for (DeliveryAddress other : repo.findByUserIdAndActiveTrueAndDefaultAddressTrue(userId)) {
            if (!other.getId().equals(target.getId())) {
                other.setDefaultAddress(false);
            }
        }
        repo.flush();
        target.setDefaultAddress(true);
    }
}