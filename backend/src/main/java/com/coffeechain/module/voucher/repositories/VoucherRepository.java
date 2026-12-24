package com.coffeechain.module.voucher.repositories;

import com.coffeechain.models.entity.voucher.Voucher;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface VoucherRepository extends JpaRepository<Voucher, Long>, JpaSpecificationExecutor<Voucher> {

    boolean existsByCodeIgnoreCase(String code);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select v from Voucher v where v.id = :id")
    Optional<Voucher> findByIdForUpdate(@Param("id") Long id);

    @Query("""
        select v from Voucher v
        where v.active = true and v.redeemPoints is not null
          and v.startAt <= :now and v.endAt > :now and v.usedCount < v.maxUses
        order by v.redeemPoints asc, v.id asc""")
    List<Voucher> findRedeemable(@Param("now") Instant now);

    @SuppressWarnings({"SqlResolve", "SqlNoDataSourceInspection"})
    @Query(value = "select tier_id from users where id = :userId", nativeQuery = true)
    Long tierIdOf(@Param("userId") Long userId);

    @SuppressWarnings({"SqlResolve", "SqlNoDataSourceInspection"})
    @Query(value = """
        select u.id from users u join roles r on r.id = u.role_id
        where r.name = 'CUSTOMER' and u.active = true and u.id in (:ids)""", nativeQuery = true)
    List<Long> findActiveCustomerIds(@Param("ids") Collection<Long> ids);
}
