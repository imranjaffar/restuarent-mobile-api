package com.rest.service;

import com.rest.dto.DepartmentKotPrintResult;
import com.rest.entities.DepartmentPrinter;
import com.rest.entities.Order;
import com.rest.entities.OrderItem;
import com.rest.repository.DepartmentPrinterRepository;
import com.rest.repository.MenuItemRepository;
import com.rest.repository.OrderRepository;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class DepartmentKotPrintingService {

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final OrderRepository orderRepository;
    private final DepartmentPrinterRepository printerRepository;
    private final MenuItemRepository menuItemRepository;

    public DepartmentKotPrintingService(
            OrderRepository orderRepository,
            DepartmentPrinterRepository printerRepository,
            MenuItemRepository menuItemRepository
    ) {
        this.orderRepository = orderRepository;
        this.printerRepository = printerRepository;
        this.menuItemRepository = menuItemRepository;
    }

    public List<DepartmentKotPrintResult> printOrder(
            Long orderId,
            String requestedDepartment,
            boolean manual
    ) {
        Order order = orderRepository.findWithItemsAndTableById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Order not found"));
        Map<String, List<OrderItem>> itemsByDepartment = groupItems(order);
        List<DepartmentPrinter> printers = printerRepository.findAllByActiveTrueOrderByDepartmentAsc();

        if (requestedDepartment != null && !requestedDepartment.isBlank()) {
            return List.of(printDepartment(
                    order,
                    requestedDepartment.trim(),
                    itemsByDepartment,
                    printers
            ));
        }

        if (itemsByDepartment.isEmpty()) {
            return List.of(new DepartmentKotPrintResult(
                    "",
                    "",
                    false,
                    "This order has no department-assigned items"
            ));
        }

        List<DepartmentKotPrintResult> results = new ArrayList<>();
        for (String department : itemsByDepartment.keySet()) {
            DepartmentPrinter printer = findPrinter(printers, department);
            if (printer == null) {
                results.add(new DepartmentKotPrintResult(
                        department,
                        "",
                        false,
                        "No active network printer is configured for this department"
                ));
            } else if (!manual && !printer.isAutoPrint()) {
                results.add(new DepartmentKotPrintResult(
                        department,
                        printer.getPrinterName(),
                        true,
                        "Automatic printing is disabled; use the department KOT screen"
                ));
            } else {
                results.add(send(order, department, printer, itemsByDepartment.get(department)));
            }
        }
        return results;
    }

    public DepartmentKotPrintResult testPrinter(Long printerId) {
        DepartmentPrinter printer = printerRepository.findById(printerId)
                .orElseThrow(() -> new IllegalArgumentException("Department printer not found"));
        try (Socket socket = new Socket()) {
            socket.connect(
                    new InetSocketAddress(printer.getIpAddress(), printer.getPort()),
                    3000
            );
            OutputStream output = socket.getOutputStream();
            output.write(new byte[]{0x1b, 0x40, 0x1b, 0x61, 0x01});
            line(output, "PRINTER TEST");
            line(output, printer.getDepartment());
            line(output, printer.getPrinterName());
            output.write(new byte[]{0x0a, 0x0a, 0x1d, 0x56, 0x00});
            output.flush();
            socket.shutdownOutput();
            return new DepartmentKotPrintResult(
                    printer.getDepartment(),
                    printer.getPrinterName(),
                    true,
                    "Test KOT sent to printer"
            );
        } catch (IOException error) {
            return new DepartmentKotPrintResult(
                    printer.getDepartment(),
                    printer.getPrinterName(),
                    false,
                    "Could not send test KOT to " + printer.getIpAddress()
                            + ":" + printer.getPort() + " (" + error.getMessage() + ")"
            );
        }
    }

    private DepartmentKotPrintResult printDepartment(
            Order order,
            String department,
            Map<String, List<OrderItem>> itemsByDepartment,
            List<DepartmentPrinter> printers
    ) {
        List<OrderItem> items = itemsByDepartment.entrySet().stream()
                .filter(entry -> entry.getKey().equalsIgnoreCase(department))
                .map(Map.Entry::getValue)
                .findFirst()
                .orElse(null);
        if (items == null) {
            return new DepartmentKotPrintResult(
                    department,
                    "",
                    false,
                    "This order has no items for the selected department"
            );
        }

        DepartmentPrinter printer = findPrinter(printers, department);
        if (printer == null) {
            return new DepartmentKotPrintResult(
                    department,
                    "",
                    false,
                    "No active network printer is configured for this department"
            );
        }
        return send(order, department, printer, items);
    }

    private DepartmentKotPrintResult send(
            Order order,
            String department,
            DepartmentPrinter printer,
            List<OrderItem> items
    ) {
        try (Socket socket = new Socket()) {
            socket.connect(
                    new InetSocketAddress(printer.getIpAddress(), printer.getPort()),
                    3000
            );
            socket.setSoTimeout(3000);
            OutputStream output = socket.getOutputStream();
            output.write(ticket(order, department, items));
            output.flush();
            socket.shutdownOutput();
            return new DepartmentKotPrintResult(
                    department,
                    printer.getPrinterName(),
                    true,
                    "KOT sent to printer"
            );
        } catch (IOException error) {
            return new DepartmentKotPrintResult(
                    department,
                    printer.getPrinterName(),
                    false,
                    "Could not send KOT to " + printer.getIpAddress()
                            + ":" + printer.getPort() + " (" + error.getMessage() + ")"
            );
        }
    }

    private Map<String, List<OrderItem>> groupItems(Order order) {
        Map<String, List<OrderItem>> grouped = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (OrderItem item : order.getItems()) {
            String department = resolveDepartment(item);
            grouped.computeIfAbsent(department, ignored -> new ArrayList<>()).add(item);
        }
        return grouped;
    }

    private String resolveDepartment(OrderItem item) {
        if (item.getDepartment() != null && !item.getDepartment().isBlank()) {
            return item.getDepartment().trim();
        }
        if (item.getMenuItemId() != null) {
            return menuItemRepository.findById(item.getMenuItemId())
                    .map(menuItem -> menuItem.getDepartment())
                    .filter(department -> department != null && !department.isBlank())
                    .map(String::trim)
                    .orElse("Unassigned");
        }
        return "Unassigned";
    }

    private DepartmentPrinter findPrinter(
            List<DepartmentPrinter> printers,
            String department
    ) {
        return printers.stream()
                .filter(printer -> printer.getDepartment().equalsIgnoreCase(department))
                .findFirst()
                .orElse(null);
    }

    private byte[] ticket(Order order, String department, List<OrderItem> items)
            throws IOException {
        boolean cancelled = "CANCELLED".equalsIgnoreCase(order.getStatus());
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        bytes.write(new byte[]{0x1b, 0x40});
        bytes.write(new byte[]{0x1b, 0x61, 0x01});
        bytes.write(new byte[]{0x1b, 0x45, 0x01});
        line(bytes, cancelled
                ? "*** CANCELLED KOT ***"
                : "*** KITCHEN ORDER ***");
        bytes.write(new byte[]{0x1b, 0x45, 0x00});
        line(bytes, department);
        bytes.write(new byte[]{0x1b, 0x61, 0x00});
        line(bytes, "Order #" + order.getId() + "  Revision " + order.getKotRevision());
        line(bytes, order.getType() + "  "
                + (order.getTable() == null
                ? "Takeaway"
                : "Table " + order.getTable().getTableNumber()));
        if (order.getOrderTime() != null) {
            line(bytes, order.getOrderTime().format(DATE_FORMAT));
        }
        if (order.getKotChangeReason() != null && !order.getKotChangeReason().isBlank()) {
            line(bytes, "Change: " + order.getKotChangeReason());
        }
        line(bytes, "--------------------------------");
        for (OrderItem item : items) {
            line(bytes, item.getQuantity() + " x " + item.getName());
            if (item.getCustomization() != null && !item.getCustomization().isBlank()) {
                line(bytes, "   Note: " + item.getCustomization());
            }
        }
        line(bytes, "--------------------------------");
        if (cancelled) {
            line(bytes, "CANCEL THIS ORDER");
        }
        bytes.write(new byte[]{0x0a, 0x0a, 0x0a, 0x1d, 0x56, 0x00});
        return bytes.toByteArray();
    }

    private void line(ByteArrayOutputStream bytes, String value) throws IOException {
        String safe = value.replaceAll("[\\p{Cntrl}]", " ");
        bytes.write(safe.getBytes(StandardCharsets.US_ASCII));
        bytes.write(0x0a);
    }

    private void line(OutputStream output, String value) throws IOException {
        String safe = value.replaceAll("[\\p{Cntrl}]", " ");
        output.write(safe.getBytes(StandardCharsets.US_ASCII));
        output.write(0x0a);
    }
}
