package com.rest.controller;

import com.rest.dto.ReportResponse;
import com.rest.dto.ReportDatasetResponse;
import com.rest.service.DetailedReportService;
import com.rest.service.ReportService;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/reports")
@CrossOrigin("*")
public class ReportController {

    private final ReportService service;
    private final DetailedReportService detailedReportService;

    public ReportController(
            ReportService service,
            DetailedReportService detailedReportService
    ) {
        this.service = service;
        this.detailedReportService = detailedReportService;
    }

    @GetMapping
    public ReportResponse getReport() {
        return service.getReport();
    }


    @GetMapping("/range")
    public ReportResponse getReportByRange(

            @RequestParam LocalDate startDate,

            @RequestParam LocalDate endDate

    ) {

        return service.getReportByDateRange(
                startDate,
                endDate
        );
    }

    @GetMapping("/data")
    public ReportDatasetResponse getDetailedReport(
            @RequestParam String type,
            @RequestParam LocalDate startDate,
            @RequestParam LocalDate endDate
    ) {
        return detailedReportService.getReport(type, startDate, endDate);
    }
}