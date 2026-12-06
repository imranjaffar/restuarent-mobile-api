package com.rest.service;

import com.rest.dto.DepartmentPrinterRequest;
import com.rest.dto.DepartmentPrinterResponse;
import com.rest.entities.DepartmentPrinter;
import com.rest.repository.DepartmentPrinterRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.regex.Pattern;

@Service
public class DepartmentPrinterService {

    private static final Pattern IPV4_PATTERN = Pattern.compile(
            "^(?:[0-9]{1,3}\\.){3}[0-9]{1,3}$"
    );

    private final DepartmentPrinterRepository repository;
    private final MenuOptionService menuOptionService;

    public DepartmentPrinterService(
            DepartmentPrinterRepository repository,
            MenuOptionService menuOptionService
    ) {
        this.repository = repository;
        this.menuOptionService = menuOptionService;
    }

    @Transactional(readOnly = true)
    public List<DepartmentPrinterResponse> getAll() {
        return repository.findAllByOrderByDepartmentAsc()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public DepartmentPrinterResponse create(DepartmentPrinterRequest request) {
        requireRequest(request);
        String department = normalizeDepartment(request.getDepartment());
        menuOptionService.validateOption("DEPARTMENT", department);
        ensureDepartmentAvailable(department, null);

        DepartmentPrinter printer = new DepartmentPrinter();
        apply(printer, request, department);
        return toResponse(repository.save(printer));
    }

    @Transactional
    public DepartmentPrinterResponse update(Long id, DepartmentPrinterRequest request) {
        requireRequest(request);
        DepartmentPrinter printer = repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Department printer not found"));
        String department = normalizeDepartment(request.getDepartment());
        menuOptionService.validateOption("DEPARTMENT", department);
        ensureDepartmentAvailable(department, id);

        apply(printer, request, department);
        return toResponse(repository.save(printer));
    }

    @Transactional
    public void delete(Long id) {
        DepartmentPrinter printer = repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Department printer not found"));
        repository.delete(printer);
    }

    private void apply(
            DepartmentPrinter printer,
            DepartmentPrinterRequest request,
            String department
    ) {
        String ipAddress = request.getIpAddress() == null
                ? ""
                : request.getIpAddress().trim();
        validateIpAddress(ipAddress);

        int port = request.getPort() == null ? 9100 : request.getPort();
        if (port < 1 || port > 65535) {
            throw new IllegalArgumentException("Printer port must be between 1 and 65535");
        }

        String printerName = request.getPrinterName() == null
                ? ""
                : request.getPrinterName().trim();
        printer.setDepartment(department);
        printer.setPrinterName(printerName.isEmpty() ? department + " Printer" : printerName);
        printer.setIpAddress(ipAddress);
        printer.setPort(port);
        printer.setActive(request.getActive() == null || request.getActive());
        printer.setAutoPrint(request.getAutoPrint() == null || request.getAutoPrint());
    }

    private void ensureDepartmentAvailable(String department, Long currentId) {
        repository.findByDepartmentIgnoreCase(department)
                .filter(existing -> !existing.getId().equals(currentId))
                .ifPresent(existing -> {
                    throw new IllegalStateException(
                            "A printer is already configured for " + department
                    );
                });
    }

    private DepartmentPrinterResponse toResponse(DepartmentPrinter printer) {
        return new DepartmentPrinterResponse(
                printer.getId(),
                printer.getDepartment(),
                printer.getPrinterName(),
                printer.getIpAddress(),
                printer.getPort(),
                printer.isActive(),
                printer.isAutoPrint()
        );
    }

    private static String normalizeDepartment(String requested) {
        String department = requested == null ? "" : requested.trim();
        if (department.isEmpty()) {
            throw new IllegalArgumentException("Department is required");
        }
        return department;
    }

    private static void validateIpAddress(String ipAddress) {
        if (!IPV4_PATTERN.matcher(ipAddress).matches()) {
            throw new IllegalArgumentException("Enter a valid IPv4 printer address");
        }
        String[] parts = ipAddress.split("\\.");
        int[] octets = new int[parts.length];
        for (int index = 0; index < parts.length; index++) {
            String part = parts[index];
            int octet = Integer.parseInt(part);
            if (octet < 0 || octet > 255) {
                throw new IllegalArgumentException("Enter a valid IPv4 printer address");
            }
            octets[index] = octet;
        }

        boolean privateNetwork = octets[0] == 10
                || octets[0] == 172 && octets[1] >= 16 && octets[1] <= 31
                || octets[0] == 192 && octets[1] == 168
                || octets[0] == 169 && octets[1] == 254;
        if (!privateNetwork) {
            throw new IllegalArgumentException(
                    "Printer address must be on a private restaurant network"
            );
        }
    }

    private static void requireRequest(DepartmentPrinterRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Printer configuration is required");
        }
    }
}
