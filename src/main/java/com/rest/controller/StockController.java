package com.rest.controller;

import com.rest.dto.*;
import com.rest.entities.InventoryItem;
import com.rest.entities.InventoryTransaction;
import com.rest.service.InventoryService;
import com.rest.service.StockService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
@RestController
@RequestMapping("/stock")
@RequiredArgsConstructor
public class StockController {


    private final StockService stockService;



    @PostMapping("/in")
    public ResponseEntity<StockResponse> addStock(
            @RequestBody StockInRequest request,
            Authentication authentication) {

        String username = authentication.getName();

        return ResponseEntity.ok(
                stockService.addStock(request,username)
        );
    }



    @PostMapping("/adjust")
    public ResponseEntity<StockResponse> adjustStock(
            @RequestBody StockAdjustmentRequest request,Authentication authentication) {

        String username = authentication.getName();

        return ResponseEntity.ok(
                stockService.adjustStock(request,username)
        );
    }



    @PostMapping("/deduct")
    public ResponseEntity<StockResponse> deductStock(
            @RequestBody StockDeductionRequest request,Authentication authentication) {

        String username = authentication.getName();


        return ResponseEntity.ok(
                stockService.deductStock(request,username)
        );
    }



//    @GetMapping("/{inventoryId}/history")
//    public ResponseEntity<List<InventoryTransaction>> history(
//            @PathVariable Long inventoryId) {
//
//
//        return ResponseEntity.ok(
//                stockService.getHistory(inventoryId)
//        );
//    }





    @GetMapping("/{inventoryId}/history")
    public ResponseEntity<List<InventoryTransactionResponse>> history(
            @PathVariable Long inventoryId) {

        return ResponseEntity.ok(
                stockService.getHistory(inventoryId)
        );
    }

    @GetMapping("/dashboard")
    public ResponseEntity<StockDashboardResponse> dashboard() {
        return ResponseEntity.ok(stockService.getDashboard());
    }

}