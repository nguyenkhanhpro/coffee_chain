package com.coffeechain.module.branch.repositories;

import com.coffeechain.models.entity.Branch;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface BranchRepository extends JpaRepository<Branch, Long>, JpaSpecificationExecutor<Branch> {
    Page<Branch> findByActiveTrue(Pageable pageable);

    List<Branch> findAllByActiveTrue();

    Optional<Branch> findByIdAndActiveTrue(Long id);
}
