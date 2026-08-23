package com.rest.dto;

import com.rest.entities.InventoryCategory;
import com.rest.entities.PackageUnit;
import com.rest.entities.TrackingType;
import com.rest.entities.Unit;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class UpdateInventoryRequest {

    private String name;

    private Unit unit;

    private BigDecimal reorderLevel;

    private TrackingType trackingType;

    private InventoryCategory category;

    private Boolean active;

    private BigDecimal packageQuantity;

    private PackageUnit packageUnit;
}