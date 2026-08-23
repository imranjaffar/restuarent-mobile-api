package com.rest.dto;

import com.rest.entities.PackageUnit;
import com.rest.entities.Unit;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;


import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@AllArgsConstructor
public class StockResponse {

    private Long inventoryId;

    private String inventoryName;

    private BigDecimal currentStock;

    private Unit stockUnit;

    private BigDecimal packageQuantity;

    private PackageUnit packageUnit;

    private Boolean lowStock;

}