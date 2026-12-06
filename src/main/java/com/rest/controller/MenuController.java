package com.rest.controller;

import com.rest.dto.MenuOptionRequest;
import com.rest.entities.MenuItem;
import com.rest.repository.MenuItemRepository;
import com.rest.service.MenuOptionService;
import com.rest.service.MenuService;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/menu")
@CrossOrigin("*") // allow Flutter app
public class MenuController {

    private final MenuService service;

    private final MenuItemRepository repo;
    private final MenuOptionService menuOptionService;


    public MenuController(
            MenuService service,
            MenuItemRepository repo,
            MenuOptionService menuOptionService
    ) {
        this.service = service;
        this.repo = repo;
        this.menuOptionService = menuOptionService;
    }



    // 🔥 GET ALL MENU ITEMS
    @GetMapping("/menu")
    public List<MenuItem> getAllMenu(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        Pageable pageable =
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));

        return repo
                .findAll(pageable)
                .getContent();
    }



    // 🔥 GET ALL MENU ITEMS
    @GetMapping("/allMenus")
    public List<MenuItem> getAllMenuWithoutPagination() {
        return repo.findAll();
    }

    @GetMapping("/search")
    public List<MenuItem> searchMenu(@RequestParam(defaultValue = "") String query) {
        return service.search(query);
    }

    @GetMapping("/department/{department}")
    public List<MenuItem> getMenuByDepartment(@PathVariable String department) {
        return service.getByDepartment(department);
    }

    @GetMapping("/options")
    public List<String> getMenuOptions(@RequestParam String type) {
        return menuOptionService.getOptions(type);
    }

    @PostMapping("/options")
    public String addMenuOption(
            @RequestParam String type,
            @RequestBody MenuOptionRequest request
    ) {
        return menuOptionService.addOption(type, request.getName());
    }

    @PutMapping("/options")
    public String renameMenuOption(
            @RequestParam String type,
            @RequestParam String oldName,
            @RequestBody MenuOptionRequest request
    ) {
        return menuOptionService.renameOption(type, oldName, request.getName());
    }

    @DeleteMapping("/options")
    public void deleteMenuOption(
            @RequestParam String type,
            @RequestParam String name
    ) {
        menuOptionService.deleteOption(type, name);
    }

    // 🔥 ADD ITEM
    @PostMapping("/add")
    public MenuItem addItem(@RequestBody MenuItem item) {
        return service.add(item);
    }

    // 🔥 UPDATE ITEM
    @PutMapping("/update/{id}")
    public MenuItem updateItem(
            @PathVariable Long id,
            @RequestBody MenuItem item
    ) {
        return service.update(id, item);
    }

    // 🔥 DELETE ITEM
    @DeleteMapping("/delete/{id}")
    public void deleteItem(@PathVariable Long id) {
        service.delete(id);
    }
}