package com.rest.controller;

import com.rest.dto.DepartmentPrinterRequest;
import com.rest.dto.DepartmentPrinterResponse;
import com.rest.dto.DepartmentKotPrintResult;
import com.rest.service.DepartmentKotPrintingService;
import com.rest.service.DepartmentPrinterService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/department-printers")
@CrossOrigin("*")
public class DepartmentPrinterController {

    private final DepartmentPrinterService service;
    private final DepartmentKotPrintingService printingService;

    public DepartmentPrinterController(
            DepartmentPrinterService service,
            DepartmentKotPrintingService printingService
    ) {
        this.service = service;
        this.printingService = printingService;
    }

    @GetMapping
    public List<DepartmentPrinterResponse> getAll() {
        return service.getAll();
    }

    @PostMapping
    public DepartmentPrinterResponse create(@RequestBody DepartmentPrinterRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    public DepartmentPrinterResponse update(
            @PathVariable Long id,
            @RequestBody DepartmentPrinterRequest request
    ) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }

    @PostMapping("/{id}/test")
    public DepartmentKotPrintResult testPrinter(@PathVariable Long id) {
        return printingService.testPrinter(id);
    }
}
