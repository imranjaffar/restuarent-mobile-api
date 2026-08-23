package com.rest.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;


@Getter
@Setter
public class StockDeductionRequest {


    @NotNull
    private Long inventoryId;


    @Positive
    private BigDecimal quantity;


    private Long orderId;

    @NotNull
    private QuantityMode quantityMode;

}