package com.rest.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;


@Getter
@Setter
public class MenuInventoryRequest {


    @NotNull
    private Long menuItemId;


    @NotNull
    private Long inventoryId;


    @NotNull
    @Positive
    private BigDecimal quantityRequired;

    @NotNull
    private QuantityMode quantityMode;


}