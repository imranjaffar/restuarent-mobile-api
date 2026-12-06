package com.rest.repository;

import com.rest.entities.TaxCategory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TaxCategoryRepository extends JpaRepository<TaxCategory, Long> {

    List<TaxCategory> findAllByActiveTrueOrderByNameAsc();

    Optional<TaxCategory> findByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCase(String name);
}
