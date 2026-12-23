package com.coffeechain.module.user.services.impl;

import com.coffeechain.exception.BadRequestException;
import com.coffeechain.exception.ConflictException;
import com.coffeechain.exception.ResourceNotFoundException;
import com.coffeechain.middleware.AuthPrincipal;
import com.coffeechain.models.dto.requests.user.CreateUserRequest;
import com.coffeechain.models.dto.requests.user.UpdateProfileRequest;
import com.coffeechain.models.dto.requests.user.UpdateUserRequest;
import com.coffeechain.models.dto.requests.user.UserSearchRequest;
import com.coffeechain.models.dto.responses.user.UserResponse;
import com.coffeechain.models.entity.User;
import com.coffeechain.models.enums.RoleName;
import com.coffeechain.module.branch.repositories.BranchRepository;
import com.coffeechain.module.role.repositories.RoleRepository;
import com.coffeechain.module.user.repositories.UserRepository;
import com.coffeechain.module.user.repositories.UserSpecifications;
import com.coffeechain.module.user.services.UserService;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import com.coffeechain.models.entity.Role;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private static final String CUSTOMER = RoleName.CUSTOMER.name();
    private static final String STAFF = RoleName.STAFF.name();
    private static final String OWNER = RoleName.OWNER.name();

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final BranchRepository branchRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional(readOnly = true)
    public UserResponse me(Long id) {
        return UserResponse.from(findActive(id));
    }

    @Override
    @Transactional
    public UserResponse updateMe(Long id, UpdateProfileRequest r) {
        User user = findActive(id);
        String phone = normalizePhone(r.phone());
        if (phone == null && user.getZaloId() == null) {
            throw new BadRequestException("user.identity.required");   // phải còn zalo_id hoặc phone
        }
        checkPhoneUnique(phone, id);
        user.setFullName(r.fullName().trim());
        user.setPhone(phone);
        return UserResponse.from(userRepository.save(user));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<UserResponse> search(AuthPrincipal actor, UserSearchRequest req, int page, int size) {
        String role = req.role();
        Long branchId = req.branchId();
        if (actor.isManager()) {                       // quản lý chỉ thấy nhân viên của chi nhánh mình
            requireBranch(actor);
            role = STAFF;
            branchId = actor.branchId();
        }
        Sort.Direction direction = "desc".equalsIgnoreCase(req.direction())
                ? Sort.Direction.DESC : Sort.Direction.ASC;
        String sortBy = req.sortBy() == null ? "id" : req.sortBy();
        var spec = UserSpecifications.matching(req.searchText(), role, branchId, req.active());
        return userRepository.findAll(spec, PageRequest.of(page, size, Sort.by(direction, sortBy)))
                .map(UserResponse::from);
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse get(AuthPrincipal actor, Long id) {
        User target = findAny(id);
        assertCanManage(actor, target);
        return UserResponse.from(target);
    }

    @Override
    @Transactional
    public UserResponse create(AuthPrincipal actor, CreateUserRequest r) {
        String roleName = r.role();
        Long branchId = r.branchId();
        if (actor.isManager()) {
            requireBranch(actor);
            if (!STAFF.equals(roleName)) {
                throw new AccessDeniedException("Quản lý chỉ được tạo nhân viên");
            }
            branchId = actor.branchId();
        }
        branchId = resolveBranch(roleName, branchId);

        String phone = r.phone().trim();
        checkPhoneUnique(phone, null);

        User user = new User();
        user.setPhone(phone);
        user.setFullName(r.fullName().trim());
        if (r.password() != null && !r.password().isBlank()) {
            user.setPasswordHash(passwordEncoder.encode(r.password()));
        }
        user.setRole(findRole(roleName));
        user.setBranchId(branchId);
        return UserResponse.from(userRepository.save(user));
    }

    @Override
    @Transactional
    public UserResponse update(AuthPrincipal actor, Long id, UpdateUserRequest r) {
        User target = findAny(id);
        assertCanManage(actor, target);
        if (CUSTOMER.equals(target.getRole().getName())) {
            throw new BadRequestException("user.customer.readonly");
        }

        String currentRole = target.getRole().getName();
        String roleName = r.role() == null ? currentRole : r.role();
        Long branchId = r.branchId() == null ? target.getBranchId() : r.branchId();

        if (actor.isManager() && (!STAFF.equals(roleName) || !Objects.equals(branchId, actor.branchId()))) {
            throw new AccessDeniedException("Quản lý không được đổi vai trò hoặc chi nhánh");
        }
        if (actor.id().equals(id) && !roleName.equals(currentRole)) {
            throw new BadRequestException("user.self.roleChange");
        }
        branchId = resolveBranch(roleName, branchId);

        String phone = r.phone().trim();
        checkPhoneUnique(phone, id);

        target.setPhone(phone);
        target.setFullName(r.fullName().trim());
        if (!roleName.equals(currentRole)) {
            target.setRole(findRole(roleName));
        }
        target.setBranchId(branchId);
        if (r.password() != null && !r.password().isBlank()) {
            target.setPasswordHash(passwordEncoder.encode(r.password()));
        }
        return UserResponse.from(userRepository.save(target));
    }

    @Override
    @Transactional
    public void delete(AuthPrincipal actor, Long id) {
        User target = findActive(id);
        assertCanManage(actor, target);
        if (actor.id().equals(id)) {
            throw new BadRequestException("user.self.delete");   // luôn còn ít nhất một chủ chuỗi
        }
        target.setActive(false);
        userRepository.save(target);
    }

    @Override
    @Transactional
    public UserResponse restore(AuthPrincipal actor, Long id) {
        User target = findAny(id);
        assertCanManage(actor, target);
        target.setActive(true);
        return UserResponse.from(userRepository.save(target));
    }

    // ---- helpers ----

    private User findAny(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("user.notFound", String.valueOf(id)));
    }

    private User findActive(Long id) {
        return userRepository.findByIdAndActiveTrue(id)
                .orElseThrow(() -> new ResourceNotFoundException("user.notFound", String.valueOf(id)));
    }

    private Role findRole(String name) {
        return roleRepository.findByName(name).orElseThrow(() -> new BadRequestException("user.role.invalid"));
    }

    // OWNER: mọi người dùng. MANAGER: chỉ STAFF cùng chi nhánh.
    private void assertCanManage(AuthPrincipal actor, User target) {
        if (actor.isOwner()) {
            return;
        }
        if (actor.isManager() && actor.branchId() != null
                && STAFF.equals(target.getRole().getName())
                && actor.branchId().equals(target.getBranchId())) {
            return;
        }
        throw new AccessDeniedException("Không có quyền với người dùng này");
    }

    private void requireBranch(AuthPrincipal actor) {
        if (actor.branchId() == null) {
            throw new AccessDeniedException("Quản lý chưa được gán chi nhánh");
        }
    }

    // STAFF/MANAGER bắt buộc có chi nhánh đang hoạt động; OWNER không thuộc chi nhánh nào
    private Long resolveBranch(String roleName, Long branchId) {
        if (OWNER.equals(roleName)) {
            return null;
        }
        if (branchId == null || branchRepository.findByIdAndActiveTrue(branchId).isEmpty()) {
            throw new BadRequestException("user.branch.invalid");
        }
        return branchId;
    }

    private void checkPhoneUnique(String phone, Long excludeId) {
        if (phone == null) {
            return;
        }
        boolean taken = excludeId == null
                ? userRepository.existsByPhone(phone)
                : userRepository.existsByPhoneAndIdNot(phone, excludeId);
        if (taken) {
            throw new ConflictException("user.phone.duplicate", phone);
        }
    }

    private static String normalizePhone(String phone) {
        return phone == null || phone.isBlank() ? null : phone.trim();
    }
}