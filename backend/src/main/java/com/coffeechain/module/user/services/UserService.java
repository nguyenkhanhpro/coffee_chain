package com.coffeechain.module.user.services;

import com.coffeechain.middleware.AuthPrincipal;
import com.coffeechain.models.dto.requests.user.CreateUserRequest;
import com.coffeechain.models.dto.requests.user.UpdateProfileRequest;
import com.coffeechain.models.dto.requests.user.UpdateUserRequest;
import com.coffeechain.models.dto.requests.user.UserSearchRequest;
import com.coffeechain.models.dto.responses.user.UserResponse;
import org.springframework.data.domain.Page;

public interface UserService {
    UserResponse me(Long id);
    UserResponse updateMe(Long id, UpdateProfileRequest request);
    Page<UserResponse> search(AuthPrincipal actor, UserSearchRequest request, int page, int size);
    UserResponse get(AuthPrincipal actor, Long id);
    UserResponse create(AuthPrincipal actor, CreateUserRequest request);
    UserResponse update(AuthPrincipal actor, Long id, UpdateUserRequest request);
    void delete(AuthPrincipal actor, Long id);
    UserResponse restore(AuthPrincipal actor, Long id);
}
