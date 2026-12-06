package com.rest.repository;

import com.rest.entities.MenuItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Modifying;

import java.util.List;

public interface MenuItemRepository extends JpaRepository<MenuItem, Long> {

    // =========================
    // SEARCH
    // =========================
    List<MenuItem> findByNameContainingIgnoreCase(String name);

    @Query("""
            SELECT m FROM MenuItem m
            WHERE LOWER(COALESCE(m.code, '')) LIKE LOWER(CONCAT('%', :query, '%'))
               OR LOWER(COALESCE(m.name, '')) LIKE LOWER(CONCAT('%', :query, '%'))
               OR LOWER(COALESCE(m.department, '')) LIKE LOWER(CONCAT('%', :query, '%'))
               OR LOWER(COALESCE(m.category, '')) LIKE LOWER(CONCAT('%', :query, '%'))
               OR LOWER(COALESCE(m.subCategory, '')) LIKE LOWER(CONCAT('%', :query, '%'))
               OR LOWER(COALESCE(m.taxCategory, '')) LIKE LOWER(CONCAT('%', :query, '%'))
            """)
    List<MenuItem> search(@Param("query") String query);

    List<MenuItem> findByDepartmentIgnoreCaseOrderByNameAsc(String department);

    @Query("""
            SELECT DISTINCT m.department FROM MenuItem m
            WHERE m.department IS NOT NULL AND TRIM(m.department) <> ''
            """)
    List<String> findDistinctDepartments();

    @Query("""
            SELECT DISTINCT m.category FROM MenuItem m
            WHERE m.category IS NOT NULL AND TRIM(m.category) <> ''
            """)
    List<String> findDistinctCategories();

    boolean existsByDepartmentIgnoreCase(String department);

    boolean existsByCategoryIgnoreCase(String category);

    boolean existsByTaxCategoryIgnoreCase(String taxCategory);

    @Query("""
            SELECT DISTINCT m.taxCategory FROM MenuItem m
            WHERE m.taxCategory IS NOT NULL AND TRIM(m.taxCategory) <> ''
            """)
    List<String> findDistinctTaxCategories();

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE MenuItem m SET m.department = :newName
            WHERE LOWER(m.department) = LOWER(:oldName)
            """)
    int renameDepartment(
            @Param("oldName") String oldName,
            @Param("newName") String newName
    );

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE MenuItem m SET m.category = :newName
            WHERE LOWER(m.category) = LOWER(:oldName)
            """)
    int renameCategory(
            @Param("oldName") String oldName,
            @Param("newName") String newName
    );

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE MenuItem m SET m.taxCategory = :newName
            WHERE LOWER(m.taxCategory) = LOWER(:oldName)
            """)
    int renameTaxCategory(
            @Param("oldName") String oldName,
            @Param("newName") String newName
    );

    // =========================
    // FILTER BY CATEGORY
    // =========================
    List<MenuItem> findByCategory(String category);

    // =========================
    // SORTING
    // =========================
    List<MenuItem> findAllByOrderByPriceAsc();

    List<MenuItem> findAllByOrderByPriceDesc();

    // =========================
    // COUNT BY CATEGORY (FOR DASHBOARD)
    // =========================
    long countByCategory(String category);

}