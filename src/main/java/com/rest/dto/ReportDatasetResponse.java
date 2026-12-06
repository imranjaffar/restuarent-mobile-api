package com.rest.dto;

import java.util.List;
import java.util.Map;

public record ReportDatasetResponse(
        String reportType,
        List<String> columns,
        List<List<Object>> rows,
        Map<String, Object> totals
) {
}
