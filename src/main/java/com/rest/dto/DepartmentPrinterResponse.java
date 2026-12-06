package com.rest.dto;

public record DepartmentPrinterResponse(
        Long id,
        String department,
        String printerName,
        String ipAddress,
        int port,
        boolean active,
        boolean autoPrint
) {
}
