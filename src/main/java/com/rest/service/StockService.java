package com.rest.service;

import com.rest.dto.*;
import com.rest.entities.*;

import java.util.UUID;


import com.rest.entities.InventoryItem;
import com.rest.repository.InventoryRepository;
import com.rest.repository.InventoryTransactionRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
@Service
@RequiredArgsConstructor
@Transactional
public class StockService {

    private final InventoryRepository inventoryRepository;
    private final InventoryTransactionRepository transactionRepository;

    public StockResponse addStock(StockInRequest request,String username) {

        InventoryItem item = findItem(request.getInventoryId());

        BigDecimal stockBefore = item.getCurrentStock();

        BigDecimal quantity = convertToBaseUnit(
                item,
                request.getQuantity(),
                request.getQuantityMode()
        );

        BigDecimal stockAfter = stockBefore.add(quantity);

        updateStock(
                item,
                stockBefore,
                stockAfter,
                quantity,
                TransactionType.STOCK_IN,
                ReferenceType.PURCHASE,
                request.getReferenceId(),
                request.getRemarks(),username
        );

        return toResponse(item);
    }

    public StockResponse adjustStock(StockAdjustmentRequest request,String username) {

        InventoryItem item = findItem(request.getInventoryId());

        BigDecimal stockBefore = item.getCurrentStock();


        BigDecimal newQuantity = convertToBaseUnit(
                item,
                request.getNewQuantity(),
                request.getQuantityMode()
        );

        BigDecimal quantityChanged = newQuantity.subtract(stockBefore);

        updateStock(
                item,
                stockBefore,
                newQuantity,
                quantityChanged,
                TransactionType.ADJUSTMENT,
                ReferenceType.MANUAL,
                null,
                request.getReason(),username
        );

        return toResponse(item);
    }

    public StockResponse deductStock(StockDeductionRequest request,String username) {

        InventoryItem item = findItem(request.getInventoryId());

        BigDecimal stockBefore = item.getCurrentStock();

        if (stockBefore.compareTo(request.getQuantity()) < 0) {
            throw new IllegalArgumentException("Insufficient stock.");
        }
        BigDecimal deduction = convertToBaseUnit(
                item,
                request.getQuantity(),
                request.getQuantityMode()
        );



        BigDecimal stockAfter = stockBefore.subtract(deduction);

        updateStock(
                item,
                stockBefore,
                stockAfter,
                deduction.negate(),
                TransactionType.ORDER_DEDUCTION,
                ReferenceType.ORDER,
                request.getOrderId(),
                "Order deduction",username
        );

        return toResponse(item);
    }

    public List<InventoryTransactionResponse> getHistory(Long inventoryId) {

        return transactionRepository
                .findByInventoryItemIdOrderByCreatedAtDesc(inventoryId)
                .stream()
                .map(InventoryTransactionResponse::toResponse)
                .toList();
    }

    private void updateStock(
            InventoryItem item,
            BigDecimal stockBefore,
            BigDecimal stockAfter,
            BigDecimal quantity,
            TransactionType transactionType,
            ReferenceType referenceType,
            Long referenceId,
            String remarks,String modifiedBy) {

        item.setCurrentStock(stockAfter);
        inventoryRepository.save(item);

        InventoryTransaction transaction = new InventoryTransaction();
        transaction.setInventoryItem(item);
        transaction.setType(transactionType);
        transaction.setQuantity(quantity);
        transaction.setStockBefore(stockBefore);
        transaction.setStockAfter(stockAfter);
        transaction.setReferenceType(referenceType);
        transaction.setReferenceId(referenceId);
        transaction.setRemarks(remarks);
        transaction.setModifiedBy(modifiedBy);
        transactionRepository.save(transaction);
    }

    private InventoryItem findItem(Long inventoryId) {

        return inventoryRepository.findById(inventoryId)
                .orElseThrow(() ->
                        new EntityNotFoundException("Inventory item not found."));
    }

    private StockResponse toResponse(InventoryItem item) {
        boolean lowStock =
                item.getCurrentStock().compareTo(item.getMinimumStock()) <= 0;

        return new StockResponse(
                item.getId(),
                item.getName(),
                item.getCurrentStock(),
                item.getUnit(),
                item.getPackageQuantity(),
                item.getPackageUnit(),
                lowStock
        );
    }


    public StockDashboardResponse getDashboard() {
        return StockDashboardResponse.builder()
                .totalItems(inventoryRepository.count())
                .activeItems(inventoryRepository.countByActiveTrue())
                .inactiveItems(inventoryRepository.countByActiveFalse())
                .lowStockItems(inventoryRepository.countLowStockItems())
                .totalTransactions(transactionRepository.count())
                .build();
    }



    private BigDecimal convertToBaseUnit(
            InventoryItem item,
            BigDecimal quantity,
            QuantityMode mode) {

        if (mode == QuantityMode.PACKAGE) {

            if (item.getPackageQuantity() == null) {
                throw new IllegalArgumentException(
                        "Package quantity is not configured for this inventory item.");
            }

            return quantity.multiply(item.getPackageQuantity());
        }

        return quantity;
    }

}