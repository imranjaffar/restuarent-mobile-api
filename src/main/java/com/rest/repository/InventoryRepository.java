package com.rest.repository;

import com.rest.entities.InventoryItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Repository
public interface InventoryRepository
        extends JpaRepository<InventoryItem, Long> {

    List<InventoryItem> findByActiveTrue();

    List<InventoryItem> findByCurrentStockLessThanEqual(BigDecimal stock);

    @Query("""
       SELECT i
       FROM InventoryItem i
       WHERE i.currentStock <= i.minimumStock
       """)
    List<InventoryItem> findLowStockItems();



        long countByActiveTrue();

        long countByActiveFalse();

        @Query("""
        select count(i)
        from InventoryItem i
        where i.currentStock <= i.minimumStock
          and i.active = true
    """)
        long countLowStockItems();

}