package com.coffeechain.module.option.repositories;

import com.coffeechain.models.entity.OptionGroup;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface OptionGroupRepository
        extends JpaRepository<OptionGroup, Long>, JpaSpecificationExecutor<OptionGroup> {

    List<OptionGroup> findByIdInAndActiveTrue(Collection<Long> ids);

    Optional<OptionGroup> findByIdAndActiveTrue(Long id);

    List<OptionGroup> findByActiveTrueOrderByNameAsc();
}