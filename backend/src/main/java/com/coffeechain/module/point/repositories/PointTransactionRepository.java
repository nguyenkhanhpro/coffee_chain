package com.coffeechain.module.point.repositories;

import com.coffeechain.models.entity.PointTransaction;
import com.coffeechain.models.enums.PointTransactionType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface PointTransactionRepository
        extends JpaRepository<PointTransaction, Long>, JpaSpecificationExecutor<PointTransaction> {

    @Query("select coalesce(sum(p.points), 0L) from PointTransaction p where p.userId = :userId")
    long balanceOf(@Param("userId") Long userId);

    boolean existsByOrderIdAndType(Long orderId, PointTransactionType type);

    List<PointTransaction> findByOrderIdAndTypeIn(Long orderId, Collection<PointTransactionType> types);
}