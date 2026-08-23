package com.rest.repository;



import com.rest.entities.InventoryItem;
import com.rest.entities.MenuInventory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;


@Repository
public interface MenuInventoryRepository
        extends JpaRepository<MenuInventory, Long> {

    List<MenuInventory> findByMenuItemId(Long menuId);

    void deleteByMenuItemId(Long menuId);



    boolean existsByMenuItemIdAndInventoryItemId(Long menuItemId, Long inventoryItemId);

}