package com.rest.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class MenuInventoryResponse {

    private Long id;

    private Long inventoryId;
    private Long menuItemId;



    private String inventoryName;

    private String unit;

    private BigDecimal quantityRequired;


}