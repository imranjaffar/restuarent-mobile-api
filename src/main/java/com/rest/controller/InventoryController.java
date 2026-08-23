package com.rest.controller;

import com.rest.dto.CreateInventoryRequest;
import com.rest.dto.InventoryResponse;
import com.rest.dto.UpdateInventoryRequest;
import com.rest.entities.InventoryItem;
import com.rest.service.InventoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/inventory")
@RequiredArgsConstructor
public class InventoryController {

    private final InventoryService inventoryService;


    @PostMapping
    public ResponseEntity<InventoryResponse> create(
            @Valid @RequestBody CreateInventoryRequest request) {

        InventoryResponse response =
                inventoryService.create(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }


    @GetMapping
    public ResponseEntity<List<InventoryResponse>> getAll() {

        return ResponseEntity.ok(
                inventoryService.getAll()
        );
    }


    @GetMapping("/{id}")
    public ResponseEntity<InventoryResponse> getById(
            @PathVariable Long id) throws Exception {

        return ResponseEntity.ok(
                inventoryService.getById(id)
        );
    }


    @GetMapping("/low-stock")
    public ResponseEntity<List<InventoryResponse>> lowStock() {

        return ResponseEntity.ok(
                inventoryService.getLowStock()
        );
    }


    @PutMapping("/{id}")
    public ResponseEntity<InventoryResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody UpdateInventoryRequest request) throws Exception {


        return ResponseEntity.ok(
                inventoryService.update(id, request)
        );
    }


    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @PathVariable Long id) throws Exception {


        inventoryService.delete(id);

        return ResponseEntity.noContent().build();
    }
}