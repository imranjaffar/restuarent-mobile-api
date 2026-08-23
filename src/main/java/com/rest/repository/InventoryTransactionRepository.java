package com.rest.repository;

import com.rest.entities.InventoryItem;
import com.rest.entities.InventoryTransaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Repository
public interface InventoryTransactionRepository
        extends JpaRepository<InventoryTransaction, Long> {

    List<InventoryTransaction> findByInventoryItemId(Long inventoryId);

    List<InventoryTransaction> findByInventoryItemIdOrderByCreatedAtDesc(Long inventoryId);

}