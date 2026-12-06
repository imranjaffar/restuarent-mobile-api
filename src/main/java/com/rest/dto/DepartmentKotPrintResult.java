package com.rest.dto;

public record DepartmentKotPrintResult(
        String department,
        String printerName,
        boolean success,
        String message
) {
}
