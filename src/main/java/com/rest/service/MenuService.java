package com.rest.service;


import com.rest.entities.MenuItem;
import com.rest.repository.MenuItemRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class MenuService {

    private final MenuItemRepository repo;
    private final MenuOptionService menuOptionService;
    private final TaxCategoryService taxCategoryService;

    public MenuService(
            MenuItemRepository repo,
            MenuOptionService menuOptionService,
            TaxCategoryService taxCategoryService
    ) {
        this.repo = repo;
        this.menuOptionService = menuOptionService;
        this.taxCategoryService = taxCategoryService;
    }

    public List<MenuItem> getAll() {
        return repo.findAll();
    }

    public List<MenuItem> search(String query) {
        String normalizedQuery = query == null ? "" : query.trim();
        if (normalizedQuery.isEmpty()) {
            return repo.findAll();
        }
        return repo.search(normalizedQuery);
    }

    public List<MenuItem> getByDepartment(String department) {
        return repo.findByDepartmentIgnoreCaseOrderByNameAsc(department.trim());
    }

    public MenuItem add(MenuItem item) {
        validateMenuOptions(item);
        item.setAvailable(true);
        item.setCreatedAt(LocalDateTime.now());
        return repo.save(item);
    }

    public MenuItem update(Long id, MenuItem item) {
        Optional<MenuItem> existing = repo.findById(id);

        if (existing.isPresent()) {
            validateMenuOptions(item);
            MenuItem m = existing.get();
            if (item.getCode() != null) {
                m.setCode(item.getCode());
            }
            if (item.getName() != null) {
                m.setName(item.getName());
            }
            if (item.getDepartment() != null) {
                m.setDepartment(item.getDepartment());
            }
            if (item.getCategory() != null) {
                m.setCategory(item.getCategory());
            }
            if (item.getSubCategory() != null) {
                m.setSubCategory(item.getSubCategory());
            }
            if (item.getTaxCategory() != null) {
                m.setTaxCategory(item.getTaxCategory());
            }
            m.setPrice(item.getPrice());
            return repo.save(m);
        }

        return null;
    }

    private void validateMenuOptions(MenuItem item) {
        menuOptionService.validateOption("DEPARTMENT", item.getDepartment());
        menuOptionService.validateOption("CATEGORY", item.getCategory());
        taxCategoryService.validateConfigured(item.getTaxCategory());
    }

    public void delete(Long id) {
        repo.deleteById(id);
    }
}