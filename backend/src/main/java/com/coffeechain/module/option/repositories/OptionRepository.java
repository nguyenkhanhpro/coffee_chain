package com.coffeechain.module.option.repositories;

import com.coffeechain.models.entity.Option;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface OptionRepository extends JpaRepository<Option, Long> {
    List<Option> findByGroupIdAndActiveTrueOrderByIdAsc(Long groupId);
    List<Option> findByGroupIdInAndActiveTrueOrderByIdAsc(Collection<Long> groupIds);
}