package com.rest.dto;

import com.rest.entities.InventoryCategory;
import com.rest.entities.PackageUnit;
import com.rest.entities.TrackingType;
import com.rest.entities.Unit;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.Data;

import java.math.BigDecimal;
@Data
public class CreateInventoryRequest {

    @NotBlank(message = "Inventory name is required.")
    private String name;

    @NotNull(message = "Unit is required.")
    private Unit unit;



    @NotNull(message = "Reorder level is required.")
    @PositiveOrZero(message = "Reorder level cannot be negative.")
    private BigDecimal reorderLevel;

    @NotNull(message = "Tracking type is required.")
    private TrackingType trackingType;

    @NotNull(message = "Inventory category is required.")
    private InventoryCategory category;

    // Optional package information
    @Positive(message = "Package quantity must be greater than zero.")
    private BigDecimal packageQuantity;

    private PackageUnit packageUnit;
}