package com.rest.service;

import com.rest.dto.MenuInventoryRequest;
import com.rest.dto.MenuInventoryResponse;
import com.rest.dto.UpdateConsumptionRequest;
import com.rest.entities.InventoryItem;
import com.rest.entities.MenuInventory;
import com.rest.repository.InventoryRepository;
import com.rest.repository.MenuInventoryRepository;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
@Service
@RequiredArgsConstructor
@Transactional
public class MenuInventoryService {

    private final MenuInventoryRepository repository;
    private final InventoryRepository inventoryRepository;

    public MenuInventoryResponse linkInventory(MenuInventoryRequest request) {
        if (request.getQuantityRequired() == null ||
                request.getQuantityRequired().compareTo(BigDecimal.ZERO) <= 0) {
            throw new RuntimeException("Quantity required must be greater than zero");
        }

        if (repository.existsByMenuItemIdAndInventoryItemId(
                request.getMenuItemId(),
                request.getInventoryId()
        )) {
            throw new RuntimeException("Inventory item already linked to this menu item");
        }

        InventoryItem inventory = inventoryRepository.findById(request.getInventoryId())
                .orElseThrow(() -> new RuntimeException("Inventory not found"));

        MenuInventory mapping = new MenuInventory();
        mapping.setMenuItemId(request.getMenuItemId());
        mapping.setInventoryItem(inventory);
        mapping.setQuantityRequired(request.getQuantityRequired());

        return toResponse(repository.save(mapping));
    }

    @Transactional(readOnly = true)
    public List<MenuInventoryResponse> getByMenuItem(Long menuItemId) {

        List<MenuInventoryResponse> MenuInventoryResponseList=new ArrayList<>();

        List<MenuInventory> menuInventoryList=repository.findByMenuItemId(menuItemId);
        MenuInventoryResponseList=menuInventoryList.stream().map(this::toResponse).toList();
return MenuInventoryResponseList;
    }

    public MenuInventoryResponse updateConsumption(Long id, UpdateConsumptionRequest request) {
        if (request.getConsumptionQuantity() == null ||
                request.getConsumptionQuantity().compareTo(BigDecimal.ZERO) <= 0) {
            throw new RuntimeException("Quantity required must be greater than zero");
        }

        MenuInventory mapping = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Menu inventory mapping not found"));

        mapping.setQuantityRequired(request.getConsumptionQuantity());

        return toResponse(repository.save(mapping));
    }

    public void unlink(Long id) {
        if (!repository.existsById(id)) {
            throw new RuntimeException("Menu inventory mapping not found");
        }

        repository.deleteById(id);
    }



    private MenuInventoryResponse toResponse(MenuInventory entity) {

        MenuInventoryResponse dto = new MenuInventoryResponse();

        dto.setId(entity.getId());
        dto.setMenuItemId(entity.getMenuItemId());
        dto.setInventoryId(entity.getInventoryItem().getId());
        dto.setInventoryName(entity.getInventoryItem().getName());
        dto.setQuantityRequired(entity.getQuantityRequired());
        dto.setUnit(entity.getInventoryItem().getUnit().name());

        return dto;
    }


    @Transactional(readOnly = true)
    public List<MenuInventory> getRecipe(Long menuItemId) {
        return repository.findByMenuItemId(menuItemId);
    }

}