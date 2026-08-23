package com.rest.dto;

import com.rest.entities.InventoryTransaction;
import com.rest.entities.TransactionType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InventoryTransactionResponse {

    private Long id;

    private Long inventoryId;
    private String inventoryName;

    private TransactionType type;

    private BigDecimal quantity;

    private BigDecimal stockBefore;
    private BigDecimal stockAfter;

    private String referenceType;

    private Long referenceId;

    private String remarks;

    private LocalDateTime createdAt;

    private String modifiedBy;

    public static InventoryTransactionResponse toResponse(InventoryTransaction tx) {

        return InventoryTransactionResponse.builder()
                .id(tx.getId())
                .inventoryId(tx.getInventoryItem().getId())
                .inventoryName(tx.getInventoryItem().getName())
                .type(tx.getType())
                .quantity(tx.getQuantity())
                .stockBefore(tx.getStockBefore())
                .stockAfter(tx.getStockAfter())
                .referenceType(tx.getReferenceType().name())
                .referenceId(tx.getReferenceId())
                .remarks(tx.getRemarks())
                .createdAt(tx.getCreatedAt())
                .modifiedBy(tx.getModifiedBy())
                .build();
    }
}