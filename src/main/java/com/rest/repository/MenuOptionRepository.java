package com.rest.repository;

import com.rest.entities.MenuOption;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MenuOptionRepository extends JpaRepository<MenuOption, Long> {

    List<MenuOption> findByTypeOrderByNameAsc(String type);

    Optional<MenuOption> findByTypeAndNameIgnoreCase(String type, String name);

    boolean existsByTypeAndNameIgnoreCase(String type, String name);

    void deleteByTypeAndNameIgnoreCase(String type, String name);
}
