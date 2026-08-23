package com.rest.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;


@Getter
@Setter
public class StockAdjustmentRequest {


    @NotNull
    private Long inventoryId;


    @PositiveOrZero
    private BigDecimal newQuantity;

    @NotNull
    private QuantityMode quantityMode;


    private String reason;
}