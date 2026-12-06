package com.rest.service;

import com.rest.dto.TaxCategoryRequest;
import com.rest.dto.TaxCategoryResponse;
import com.rest.entities.TaxCategory;
import com.rest.repository.MenuItemRepository;
import com.rest.repository.TaxCategoryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

@Service
public class TaxCategoryService {

    private final TaxCategoryRepository taxCategoryRepository;
    private final MenuItemRepository menuItemRepository;

    public TaxCategoryService(
            TaxCategoryRepository taxCategoryRepository,
            MenuItemRepository menuItemRepository
    ) {
        this.taxCategoryRepository = taxCategoryRepository;
        this.menuItemRepository = menuItemRepository;
    }

    @Transactional(readOnly = true)
    public List<TaxCategoryResponse> getAll() {
        Map<String, TaxCategoryResponse> categories = new TreeMap<>();

        for (String legacyName : menuItemRepository.findDistinctTaxCategories()) {
            if (legacyName != null && !legacyName.isBlank()) {
                String name = legacyName.trim();
                categories.put(name.toLowerCase(Locale.ROOT),
                        new TaxCategoryResponse(null, name, null, false));
            }
        }
        for (TaxCategory category : taxCategoryRepository.findAll()) {
            categories.put(category.getName().toLowerCase(Locale.ROOT),
                    toResponse(category));
        }

        return new ArrayList<>(categories.values());
    }

    @Transactional(readOnly = true)
    public List<TaxCategoryResponse> getActive() {
        return taxCategoryRepository.findAllByActiveTrueOrderByNameAsc()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public TaxCategoryResponse create(TaxCategoryRequest request) {
        String name = normalizeName(request.getName());
        BigDecimal rate = validateRate(request.getRate());
        if (taxCategoryRepository.existsByNameIgnoreCase(name)) {
            throw new IllegalStateException("Tax category already exists: " + name);
        }

        TaxCategory category = new TaxCategory();
        category.setName(name);
        category.setRate(rate);
        category.setActive(true);
        return toResponse(taxCategoryRepository.save(category));
    }

    @Transactional
    public TaxCategoryResponse update(Long id, TaxCategoryRequest request) {
        TaxCategory category = taxCategoryRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Tax category not found"));
        String name = normalizeName(request.getName());
        BigDecimal rate = validateRate(request.getRate());

        taxCategoryRepository.findByNameIgnoreCase(name)
                .filter(existing -> !existing.getId().equals(id))
                .ifPresent(existing -> {
                    throw new IllegalStateException("Tax category already exists: " + name);
                });

        if (!category.getName().equalsIgnoreCase(name)) {
            menuItemRepository.renameTaxCategory(category.getName(), name);
        }
        category.setName(name);
        category.setRate(rate);
        return toResponse(taxCategoryRepository.save(category));
    }

    @Transactional
    public void delete(Long id) {
        TaxCategory category = taxCategoryRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Tax category not found"));
        if (menuItemRepository.existsByTaxCategoryIgnoreCase(category.getName())) {
            throw new IllegalStateException(
                    "Cannot delete a tax category used by menu items; update those items first"
            );
        }
        taxCategoryRepository.delete(category);
    }

    @Transactional(readOnly = true)
    public TaxCategory getRequiredActive(String requestedName) {
        String name = normalizeName(requestedName);
        TaxCategory category = taxCategoryRepository.findByNameIgnoreCase(name)
                .filter(TaxCategory::isActive)
                .orElseThrow(() -> new IllegalStateException(
                        "Tax category is not configured or active: " + name
                ));
        return category;
    }

    @Transactional(readOnly = true)
    public void validateConfigured(String requestedName) {
        getRequiredActive(requestedName);
    }

    private TaxCategoryResponse toResponse(TaxCategory category) {
        return new TaxCategoryResponse(
                category.getId(),
                category.getName(),
                category.getRate(),
                category.isActive()
        );
    }

    private static BigDecimal validateRate(BigDecimal rate) {
        if (rate == null || rate.compareTo(BigDecimal.ZERO) < 0
                || rate.compareTo(new BigDecimal("100")) > 0) {
            throw new IllegalArgumentException("Tax rate must be between 0 and 100");
        }
        return rate.setScale(3, java.math.RoundingMode.HALF_UP);
    }

    private static String normalizeName(String name) {
        String normalized = name == null ? "" : name.trim();
        if (normalized.isEmpty()) {
            throw new IllegalArgumentException("Tax category name is required");
        }
        return normalized;
    }
}
