package com.rest.service;

import com.rest.entities.MenuOption;
import com.rest.repository.DepartmentPrinterRepository;
import com.rest.repository.MenuItemRepository;
import com.rest.repository.MenuOptionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

@Service
public class MenuOptionService {

    private final MenuOptionRepository optionRepository;
    private final MenuItemRepository menuItemRepository;
    private final DepartmentPrinterRepository departmentPrinterRepository;

    public MenuOptionService(
            MenuOptionRepository optionRepository,
            MenuItemRepository menuItemRepository,
            DepartmentPrinterRepository departmentPrinterRepository
    ) {
        this.optionRepository = optionRepository;
        this.menuItemRepository = menuItemRepository;
        this.departmentPrinterRepository = departmentPrinterRepository;
    }

    @Transactional(readOnly = true)
    public List<String> getOptions(String requestedType) {
        String type = normalizeType(requestedType);
        Map<String, String> options = new TreeMap<>();

        getMenuValues(type).forEach(name -> addNormalized(options, name));
        optionRepository.findByTypeOrderByNameAsc(type)
                .forEach(option -> addNormalized(options, option.getName()));

        return List.copyOf(options.values());
    }

    @Transactional
    public String addOption(String requestedType, String requestedName) {
        String type = normalizeType(requestedType);
        String name = normalizeName(requestedName);
        if (getOptions(type).stream().anyMatch(value -> value.equalsIgnoreCase(name))) {
            throw new IllegalStateException(type + " already exists: " + name);
        }

        MenuOption option = new MenuOption();
        option.setType(type);
        option.setName(name);
        optionRepository.save(option);
        return name;
    }

    @Transactional
    public String renameOption(String requestedType, String requestedOldName, String requestedNewName) {
        String type = normalizeType(requestedType);
        String oldName = normalizeName(requestedOldName);
        String newName = normalizeName(requestedNewName);

        if (getOptions(type).stream().noneMatch(value -> value.equalsIgnoreCase(oldName))) {
            throw new IllegalArgumentException(type + " not found: " + oldName);
        }
        if (!oldName.equalsIgnoreCase(newName)
                && getOptions(type).stream().anyMatch(value -> value.equalsIgnoreCase(newName))) {
            throw new IllegalStateException(type + " already exists: " + newName);
        }

        renameMenuItemValues(type, oldName, newName);
        if ("DEPARTMENT".equals(type)) {
            departmentPrinterRepository.renameDepartment(oldName, newName);
        }
        optionRepository.findByTypeAndNameIgnoreCase(type, oldName).ifPresent(option -> {
            optionRepository.delete(option);
            optionRepository.flush();
        });

        if (!optionRepository.existsByTypeAndNameIgnoreCase(type, newName)) {
            MenuOption renamed = new MenuOption();
            renamed.setType(type);
            renamed.setName(newName);
            optionRepository.save(renamed);
        }
        return newName;
    }

    @Transactional
    public void deleteOption(String requestedType, String requestedName) {
        String type = normalizeType(requestedType);
        String name = normalizeName(requestedName);

        if (getOptions(type).stream().noneMatch(value -> value.equalsIgnoreCase(name))) {
            throw new IllegalArgumentException(type + " not found: " + name);
        }
        boolean usedByPrinter = "DEPARTMENT".equals(type)
                && departmentPrinterRepository.existsByDepartmentIgnoreCase(name);
        if (isUsedByMenuItems(type, name) || usedByPrinter) {
            throw new IllegalStateException(
                    "Cannot delete " + type.toLowerCase(Locale.ROOT)
                            + " '" + name + "' while menu items or printers use it"
            );
        }

        optionRepository.deleteByTypeAndNameIgnoreCase(type, name);
    }

    @Transactional(readOnly = true)
    public void validateOption(String requestedType, String requestedName) {
        String type = normalizeType(requestedType);
        String name = normalizeName(requestedName);
        if (getOptions(type).stream().noneMatch(value -> value.equalsIgnoreCase(name))) {
            throw new IllegalArgumentException("Select a valid " + type.toLowerCase(Locale.ROOT));
        }
    }

    private List<String> getMenuValues(String type) {
        return "DEPARTMENT".equals(type)
                ? menuItemRepository.findDistinctDepartments()
                : menuItemRepository.findDistinctCategories();
    }

    private void renameMenuItemValues(String type, String oldName, String newName) {
        if ("DEPARTMENT".equals(type)) {
            menuItemRepository.renameDepartment(oldName, newName);
        } else {
            menuItemRepository.renameCategory(oldName, newName);
        }
    }

    private boolean isUsedByMenuItems(String type, String name) {
        return "DEPARTMENT".equals(type)
                ? menuItemRepository.existsByDepartmentIgnoreCase(name)
                : menuItemRepository.existsByCategoryIgnoreCase(name);
    }

    private static String normalizeType(String requestedType) {
        String type = requestedType == null
                ? ""
                : requestedType.trim().toUpperCase(Locale.ROOT);
        if (!"DEPARTMENT".equals(type) && !"CATEGORY".equals(type)) {
            throw new IllegalArgumentException("Type must be DEPARTMENT or CATEGORY");
        }
        return type;
    }

    private static String normalizeName(String requestedName) {
        String name = requestedName == null ? "" : requestedName.trim();
        if (name.isEmpty()) {
            throw new IllegalArgumentException("Name is required");
        }
        return name;
    }

    private static void addNormalized(Map<String, String> options, String value) {
        if (value == null || value.isBlank()) return;
        String normalized = value.trim();
        options.putIfAbsent(normalized.toLowerCase(Locale.ROOT), normalized);
    }
}
