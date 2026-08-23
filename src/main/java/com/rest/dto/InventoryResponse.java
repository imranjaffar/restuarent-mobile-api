package com.rest.dto;

import com.rest.entities.InventoryCategory;
import com.rest.entities.PackageUnit;
import com.rest.entities.TrackingType;
import com.rest.entities.Unit;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.UUID;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class InventoryResponse {

    private Long id;

    private String name;

    private Unit unit;

    private BigDecimal currentStock;

    private BigDecimal reorderLevel;

    private TrackingType trackingType;

    private InventoryCategory category;

    private BigDecimal packageQuantity;

    private PackageUnit packageUnit;

    private Boolean active;

    private Boolean lowStock;
}