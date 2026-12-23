package com.coffeechain.module.user.repositories;

import com.coffeechain.models.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import org.springframework.data.domain.Pageable;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long>, JpaSpecificationExecutor<User> {
    Optional<User> findByIdAndActiveTrue(Long id);
    Optional<User> findByZaloId(String zaloId);
    Optional<User> findByPhone(String phone);
    boolean existsByPhone(String phone);
    boolean existsByPhoneAndIdNot(String phone, Long id);
    boolean existsByRoleName(String roleName);
    boolean existsByTierId(Long tierId);
    @EntityGraph(attributePaths = {"role", "tier"})
    Page<User> findAll(Specification<User> spec, Pageable pageable);

}
