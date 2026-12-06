package com.rest.repository;

import com.rest.entities.DepartmentPrinter;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface DepartmentPrinterRepository extends JpaRepository<DepartmentPrinter, Long> {

    List<DepartmentPrinter> findAllByOrderByDepartmentAsc();

    List<DepartmentPrinter> findAllByActiveTrueOrderByDepartmentAsc();

    Optional<DepartmentPrinter> findByDepartmentIgnoreCase(String department);

    boolean existsByDepartmentIgnoreCase(String department);

    @Modifying
    @Query("""
            update DepartmentPrinter printer
            set printer.department = :newName
            where lower(printer.department) = lower(:oldName)
            """)
    void renameDepartment(
            @Param("oldName") String oldName,
            @Param("newName") String newName
    );
}
