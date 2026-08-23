package com.rest.dto;

import com.rest.entities.ReferenceType;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;


import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
public class StockInRequest {

    @NotNull(message = "Inventory id is required.")
    private Long inventoryId;

    /**
     * Number of packages received.
     *
     * Example:
     * Whisky bottles received = 24
     * Coke cartons received = 10
     */
    @NotNull(message = "Received quantity is required.")
    @Positive(message = "Received quantity must be greater than zero.")
    private BigDecimal quantity;

    @NotNull
    private QuantityMode quantityMode;

    /**
     * PURCHASE / RETURN / TRANSFER etc.
     */
    private ReferenceType referenceType;

    /**
     * Purchase id, supplier invoice id, etc.
     */
    private Long referenceId;

    private String remarks;
}