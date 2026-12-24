package com.coffeechain.module.voucher.repositories;

import com.coffeechain.models.entity.voucher.UserVoucher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;

public interface UserVoucherRepository extends JpaRepository<UserVoucher, Long>, JpaSpecificationExecutor<UserVoucher> {

    Optional<UserVoucher> findByIdAndUserId(Long id, Long userId);

    @Override
    @EntityGraph(attributePaths = "voucher")
    Page<UserVoucher> findAll(Specification<UserVoucher> spec, Pageable pageable);
}