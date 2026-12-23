package com.coffeechain.module.menu.repositories;

import com.coffeechain.models.entity.BranchProduct;
import com.coffeechain.models.entity.BranchProductId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BranchProductRepository extends JpaRepository<BranchProduct, BranchProductId> {

    @Query("select bp from BranchProduct bp where bp.id.branchId = :branchId")
    List<BranchProduct> findAllByBranchId(@Param("branchId") Long branchId);
}