package com.rest.service;

import com.rest.dto.CreateInventoryRequest;
import com.rest.dto.InventoryResponse;
import com.rest.dto.UpdateInventoryRequest;
import com.rest.entities.InventoryItem;

import java.util.List;
import java.util.UUID;

public interface InventoryService {

    InventoryResponse create(CreateInventoryRequest request);

    InventoryResponse update(Long id,
                             UpdateInventoryRequest request) throws Exception;

    InventoryResponse getById(Long id) throws Exception;

    List<InventoryResponse> getAll();

    List<InventoryResponse> getLowStock();

    void delete(Long id) throws Exception;

}