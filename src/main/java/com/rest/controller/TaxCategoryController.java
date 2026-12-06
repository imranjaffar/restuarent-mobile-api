package com.rest.controller;

import com.rest.dto.TaxCategoryRequest;
import com.rest.dto.TaxCategoryResponse;
import com.rest.service.TaxCategoryService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/tax-categories")
@CrossOrigin("*")
public class TaxCategoryController {

    private final TaxCategoryService taxCategoryService;

    public TaxCategoryController(TaxCategoryService taxCategoryService) {
        this.taxCategoryService = taxCategoryService;
    }

    @GetMapping
    public List<TaxCategoryResponse> getAll() {
        return taxCategoryService.getAll();
    }

    @GetMapping("/active")
    public List<TaxCategoryResponse> getActive() {
        return taxCategoryService.getActive();
    }

    @PostMapping
    public TaxCategoryResponse create(@RequestBody TaxCategoryRequest request) {
        return taxCategoryService.create(request);
    }

    @PutMapping("/{id}")
    public TaxCategoryResponse update(
            @PathVariable Long id,
            @RequestBody TaxCategoryRequest request
    ) {
        return taxCategoryService.update(id, request);
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id) {
        taxCategoryService.delete(id);
    }
}
