package com.rest.controller;

import com.rest.dto.MenuInventoryRequest;
import com.rest.dto.MenuInventoryResponse;
import com.rest.dto.UpdateConsumptionRequest;
import com.rest.entities.MenuInventory;
import com.rest.service.MenuInventoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
@RestController
@RequestMapping("/menu-inventory")
@CrossOrigin("*") // allow Flutter app
@RequiredArgsConstructor
public class MenuInventoryController {


    private final MenuInventoryService menuInventoryService;



    @PostMapping("/link")
    public ResponseEntity<MenuInventoryResponse> linkInventory(
            @RequestBody MenuInventoryRequest request) {


        return ResponseEntity.ok(
                menuInventoryService.linkInventory(
                        request
                )
        );
    }



    @GetMapping("/menu/{menuItemId}")
    public ResponseEntity<List<MenuInventoryResponse>> getMenuInventory(
            @PathVariable Long menuItemId) {


        return ResponseEntity.ok(
                menuInventoryService
                        .getByMenuItem(menuItemId)
        );
    }



    @PutMapping("/{id}")
    public ResponseEntity<MenuInventoryResponse> updateConsumption(
            @PathVariable Long id,
            @RequestBody UpdateConsumptionRequest request) {


        return ResponseEntity.ok(
                menuInventoryService
                        .updateConsumption(id, request)
        );
    }



    @DeleteMapping("/{id}")
    public ResponseEntity<Void> unlink(
            @PathVariable Long id) {


        menuInventoryService.unlink(id);

        return ResponseEntity.noContent().build();
    }
}