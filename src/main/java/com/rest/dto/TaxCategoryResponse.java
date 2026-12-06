package com.rest.dto;

import java.math.BigDecimal;

public record TaxCategoryResponse(
        Long id,
        String name,
        BigDecimal rate,
        boolean active
) {
}
