package com.rest.service;

import com.rest.dto.ReportDatasetResponse;
import com.rest.entities.Order;
import com.rest.entities.OrderItem;
import com.rest.repository.OrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class DetailedReportService {

    private final OrderRepository orderRepository;

    public DetailedReportService(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    @Transactional(readOnly = true)
    public ReportDatasetResponse getReport(
            String requestedType,
            LocalDate startDate,
            LocalDate endDate
    ) {
        if (startDate == null || endDate == null || endDate.isBefore(startDate)) {
            throw new IllegalArgumentException("Select a valid report date range");
        }

        String type = requestedType == null
                ? ""
                : requestedType.trim().toUpperCase(Locale.ROOT);
        LocalDateTime start = startDate.atStartOfDay();
        LocalDateTime end = endDate.plusDays(1).atStartOfDay().minusNanos(1);

        return switch (type) {
            case "DETAILED_SALES" -> detailedSales(type, paidOrders(start, end));
            case "ITEM_SALES" -> itemSales(type, paidOrders(start, end));
            case "CASHIER" -> cashier(type, paidOrders(start, end));
            case "CANCELLED_ITEMS" -> cancelledItems(type, cancelledOrders(start, end));
            case "BILLWISE" -> billwise(type, paidOrders(start, end));
            case "SETTLEMENT" -> settlement(type, paidOrders(start, end));
            case "GST_SUMMARY" -> gstSummary(type, paidOrders(start, end));
            case "GST_EXPORT" -> gstExport(type, paidOrders(start, end));
            default -> throw new IllegalArgumentException("Unsupported report type: " + type);
        };
    }

    private List<Order> paidOrders(LocalDateTime start, LocalDateTime end) {
        return orderRepository.findByStatusAndPaidAtBetweenOrderByPaidAtAsc(
                "PAID",
                start,
                end
        );
    }

    private List<Order> cancelledOrders(LocalDateTime start, LocalDateTime end) {
        return orderRepository.findByStatusAndCancelledAtBetweenOrderByCancelledAtAsc(
                "CANCELLED",
                start,
                end
        );
    }

    private ReportDatasetResponse detailedSales(String type, List<Order> orders) {
        List<List<Object>> rows = new ArrayList<>();
        BigDecimal taxable = BigDecimal.ZERO;
        BigDecimal tax = BigDecimal.ZERO;
        BigDecimal gross = BigDecimal.ZERO;
        long quantity = 0;

        for (Order order : orders) {
            for (OrderItem item : order.getItems()) {
                BigDecimal lineTaxable = taxable(item);
                BigDecimal lineTax = item.getTaxAmount();
                BigDecimal lineGross = lineTaxable.add(lineTax);
                quantity += item.getQuantity();
                taxable = taxable.add(lineTaxable);
                tax = tax.add(lineTax);
                gross = gross.add(lineGross);
                rows.add(Arrays.asList(
                        order.getId(),
                        order.getPaidAt(),
                        order.getType(),
                        table(order),
                        item.getName(),
                        item.getQuantity(),
                        amount(item.getPrice()),
                        lineTaxable,
                        item.hasTaxSnapshot()
                                ? valueOrBlank(item.getTaxCategory())
                                : "Legacy / not recorded",
                        item.hasTaxSnapshot() ? item.getTaxRate() : "",
                        lineTax,
                        item.getCgstAmount(),
                        item.getSgstAmount(),
                        lineGross,
                        valueOrUnknown(order.getSettledBy())
                ));
            }
        }
        return dataset(
                type,
                List.of("Bill Ref", "Paid At", "Order Type", "Table", "Item",
                        "Qty", "Unit Price", "Taxable Value", "Tax Category",
                        "GST Rate %", "GST", "CGST", "SGST", "Line Total", "Cashier"),
                rows,
                Map.of("bills", orders.size(), "quantity", quantity,
                        "taxableValue", taxable, "gst", tax, "grossSales", gross)
        );
    }

    private ReportDatasetResponse itemSales(String type, List<Order> orders) {
        Map<String, ItemAggregate> aggregates = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (Order order : orders) {
            for (OrderItem item : order.getItems()) {
                String key = item.getMenuItemId() + ":" + item.getName();
                ItemAggregate aggregate = aggregates.computeIfAbsent(
                        key,
                        ignored -> new ItemAggregate(item.getName())
                );
                aggregate.quantity += item.getQuantity();
                aggregate.taxable = aggregate.taxable.add(taxable(item));
                aggregate.tax = aggregate.tax.add(item.getTaxAmount());
                aggregate.gross = aggregate.gross.add(taxable(item)).add(item.getTaxAmount());
            }
        }

        List<List<Object>> rows = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        long totalQuantity = 0;
        for (ItemAggregate item : aggregates.values()) {
            total = total.add(item.gross);
            totalQuantity += item.quantity;
            rows.add(List.of(item.name, item.quantity, item.taxable, item.tax, item.gross));
        }
        return dataset(
                type,
                List.of("Item", "Quantity Sold", "Taxable Value", "GST", "Gross Sales"),
                rows,
                Map.of("items", aggregates.size(), "quantity", totalQuantity, "grossSales", total)
        );
    }

    private ReportDatasetResponse cashier(String type, List<Order> orders) {
        Map<String, CashierAggregate> aggregates = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (Order order : orders) {
            String cashier = valueOrUnknown(order.getSettledBy());
            CashierAggregate aggregate = aggregates.computeIfAbsent(
                    cashier,
                    ignored -> new CashierAggregate()
            );
            aggregate.count++;
            aggregate.total = aggregate.total.add(amount(order.getTotalAmount()));
            String method = order.getPaymentMethod() == null
                    ? "UNKNOWN"
                    : order.getPaymentMethod().toUpperCase(Locale.ROOT);
            aggregate.methods.merge(method, amount(order.getTotalAmount()), BigDecimal::add);
        }

        List<List<Object>> rows = new ArrayList<>();
        for (Map.Entry<String, CashierAggregate> entry : aggregates.entrySet()) {
            CashierAggregate value = entry.getValue();
            rows.add(Arrays.asList(
                    entry.getKey(),
                    value.count,
                    value.methods.getOrDefault("CASH", BigDecimal.ZERO),
                    value.methods.getOrDefault("UPI", BigDecimal.ZERO),
                    value.methods.getOrDefault("CARD", BigDecimal.ZERO),
                    value.total
            ));
        }
        return dataset(
                type,
                List.of("Cashier", "Bills Settled", "Cash", "UPI", "Card", "Total Collected"),
                rows,
                Map.of("bills", orders.size(), "totalCollected", totalOrders(orders))
        );
    }

    private ReportDatasetResponse cancelledItems(String type, List<Order> orders) {
        List<List<Object>> rows = new ArrayList<>();
        BigDecimal cancelledValue = BigDecimal.ZERO;
        long quantity = 0;
        for (Order order : orders) {
            for (OrderItem item : order.getItems()) {
                BigDecimal lineValue = taxable(item).add(item.getTaxAmount());
                cancelledValue = cancelledValue.add(lineValue);
                quantity += item.getQuantity();
                rows.add(Arrays.asList(
                        order.getId(),
                        order.getCancelledAt(),
                        order.getType(),
                        table(order),
                        item.getName(),
                        item.getQuantity(),
                        lineValue,
                        valueOrBlank(order.getKotChangeReason()),
                        valueOrUnknown(order.getCancelledBy())
                ));
            }
        }
        return dataset(
                type,
                List.of("Order Ref", "Cancelled At", "Order Type", "Table", "Item",
                        "Qty", "Cancelled Value", "Reason", "Cancelled By"),
                rows,
                Map.of("cancelledOrders", orders.size(), "quantity", quantity,
                        "cancelledValue", cancelledValue)
        );
    }

    private ReportDatasetResponse billwise(String type, List<Order> orders) {
        List<List<Object>> rows = new ArrayList<>();
        for (Order order : orders) {
            rows.add(orderRow(order));
        }
        return dataset(type, orderColumns(), rows,
                Map.of("bills", orders.size(), "total", totalOrders(orders)));
    }

    private ReportDatasetResponse settlement(String type, List<Order> orders) {
        List<List<Object>> rows = new ArrayList<>();
        BigDecimal cash = BigDecimal.ZERO;
        BigDecimal upi = BigDecimal.ZERO;
        BigDecimal card = BigDecimal.ZERO;
        for (Order order : orders) {
            BigDecimal total = amount(order.getTotalAmount());
            switch (order.getPaymentMethod() == null ? "" : order.getPaymentMethod().toUpperCase(Locale.ROOT)) {
                case "CASH" -> cash = cash.add(total);
                case "UPI" -> upi = upi.add(total);
                case "CARD" -> card = card.add(total);
                default -> { }
            }
            rows.add(Arrays.asList(
                    order.getId(),
                    order.getPaidAt(),
                    valueOrUnknown(order.getSettledBy()),
                    valueOrUnknown(order.getPaymentMethod()),
                    total
            ));
        }
        return dataset(
                type,
                List.of("Bill Ref", "Settled At", "Cashier", "Payment Method", "Amount"),
                rows,
                Map.of("cash", cash, "upi", upi, "card", card, "total", totalOrders(orders))
        );
    }

    private ReportDatasetResponse gstSummary(String type, List<Order> orders) {
        Map<String, GstAggregate> aggregates = new TreeMap<>();
        for (Order order : orders) {
            for (OrderItem item : order.getItems()) {
                if (!item.hasTaxSnapshot()
                        || item.getTaxCategory() == null
                        || item.getTaxCategory().isBlank()) continue;
                String key = item.getTaxCategory() + "|" + item.getTaxRate().stripTrailingZeros();
                GstAggregate aggregate = aggregates.computeIfAbsent(
                        key,
                        ignored -> new GstAggregate(item.getTaxCategory(), item.getTaxRate())
                );
                aggregate.taxable = aggregate.taxable.add(taxable(item));
                aggregate.cgst = aggregate.cgst.add(item.getCgstAmount());
                aggregate.sgst = aggregate.sgst.add(item.getSgstAmount());
                aggregate.invoices.add(order.getId());
            }
        }

        List<List<Object>> rows = new ArrayList<>();
        BigDecimal taxable = BigDecimal.ZERO;
        BigDecimal cgst = BigDecimal.ZERO;
        BigDecimal sgst = BigDecimal.ZERO;
        long legacyItemsExcluded = 0;
        for (Order order : orders) {
            legacyItemsExcluded += order.getItems().stream()
                    .filter(item -> !item.hasTaxSnapshot())
                    .count();
        }
        for (GstAggregate value : aggregates.values()) {
            taxable = taxable.add(value.taxable);
            cgst = cgst.add(value.cgst);
            sgst = sgst.add(value.sgst);
            rows.add(List.of(
                    value.category,
                    value.rate,
                    value.taxable,
                    value.rate.divide(new BigDecimal("2"), 3, java.math.RoundingMode.HALF_UP),
                    value.cgst,
                    value.rate.divide(new BigDecimal("2"), 3, java.math.RoundingMode.HALF_UP),
                    value.sgst,
                    value.cgst.add(value.sgst),
                    value.invoices.size()
            ));
        }
        return dataset(
                type,
                List.of("Tax Category", "GST Rate %", "Taxable Value", "CGST Rate %",
                        "CGST", "SGST Rate %", "SGST", "Total GST", "Bills"),
                rows,
                Map.of("taxableValue", taxable, "cgst", cgst, "sgst", sgst,
                        "totalGst", cgst.add(sgst), "legacyItemsExcluded", legacyItemsExcluded)
        );
    }

    private ReportDatasetResponse gstExport(String type, List<Order> orders) {
        List<List<Object>> rows = new ArrayList<>();
        Set<Long> invoicesWithSnapshots = new HashSet<>();
        long legacyItemsExcluded = 0;
        for (Order order : orders) {
            Map<String, GstAggregate> byRate = new TreeMap<>();
            for (OrderItem item : order.getItems()) {
                if (!item.hasTaxSnapshot()
                        || item.getTaxCategory() == null
                        || item.getTaxCategory().isBlank()) {
                    legacyItemsExcluded++;
                    continue;
                }
                String key = item.getTaxCategory() + "|" + item.getTaxRate().stripTrailingZeros();
                GstAggregate aggregate = byRate.computeIfAbsent(
                        key,
                        ignored -> new GstAggregate(item.getTaxCategory(), item.getTaxRate())
                );
                aggregate.taxable = aggregate.taxable.add(taxable(item));
                aggregate.cgst = aggregate.cgst.add(item.getCgstAmount());
                aggregate.sgst = aggregate.sgst.add(item.getSgstAmount());
            }
            if (!byRate.isEmpty()) invoicesWithSnapshots.add(order.getId());
            boolean firstRate = true;
            for (GstAggregate value : byRate.values()) {
                rows.add(Arrays.asList(
                        order.getId(),
                        order.getPaidAt(),
                        "B2C",
                        value.category,
                        value.rate,
                        value.taxable,
                        value.cgst,
                        value.sgst,
                        value.cgst.add(value.sgst),
                        firstRate ? order.getTotalAmount() : ""
                ));
                firstRate = false;
            }
        }
        return dataset(
                type,
                List.of("Invoice Ref", "Invoice Date", "Supply Type", "Tax Category",
                        "GST Rate %", "Taxable Value", "CGST", "SGST", "Total GST",
                        "Invoice Value"),
                rows,
                Map.of("invoicesWithTaxSnapshots", invoicesWithSnapshots.size(),
                        "legacyItemsExcluded", legacyItemsExcluded,
                        "totalGst", orders.stream()
                                .map(Order::getTotalTax)
                                .reduce(BigDecimal.ZERO, BigDecimal::add))
        );
    }

    private List<Object> orderRow(Order order) {
        return Arrays.asList(
                order.getId(),
                order.getPaidAt(),
                order.getType(),
                table(order),
                orderSubtotal(order),
                order.getTotalTax(),
                order.getCgstAmount(),
                order.getSgstAmount(),
                order.getTotalAmount(),
                valueOrUnknown(order.getPaymentMethod()),
                valueOrUnknown(order.getSettledBy())
        );
    }

    private List<String> orderColumns() {
        return List.of("Bill Ref", "Paid At", "Order Type", "Table", "Taxable Value",
                "GST", "CGST", "SGST", "Bill Total", "Payment Method", "Cashier");
    }

    private ReportDatasetResponse dataset(
            String type,
            List<String> columns,
            List<List<Object>> rows,
            Map<String, Object> totals
    ) {
        return new ReportDatasetResponse(type, columns, rows, totals);
    }

    private BigDecimal totalOrders(List<Order> orders) {
        return orders.stream()
                .map(order -> amount(order.getTotalAmount()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal orderSubtotal(Order order) {
        if (order.getSubtotalAmount().signum() == 0
                && order.getTotalAmount() != 0) {
            return amount(order.getTotalAmount());
        }
        return order.getSubtotalAmount();
    }

    private BigDecimal taxable(OrderItem item) {
        if (!item.hasTaxSnapshot()
                || item.getTaxCategory() == null
                || item.getTaxCategory().isBlank()) {
            return amount(item.getPrice())
                    .multiply(BigDecimal.valueOf(item.getQuantity()))
                    .setScale(2, java.math.RoundingMode.HALF_UP);
        }
        return item.getTaxableAmount();
    }

    private BigDecimal amount(double value) {
        return BigDecimal.valueOf(value).setScale(2, java.math.RoundingMode.HALF_UP);
    }

    private String table(Order order) {
        return order.getTable() == null ? "Takeaway" : order.getTable().getTableNumber();
    }

    private String valueOrUnknown(String value) {
        return value == null || value.isBlank() ? "Unknown" : value;
    }

    private String valueOrBlank(String value) {
        return value == null ? "" : value;
    }

    private static class ItemAggregate {
        private final String name;
        private long quantity;
        private BigDecimal taxable = BigDecimal.ZERO;
        private BigDecimal tax = BigDecimal.ZERO;
        private BigDecimal gross = BigDecimal.ZERO;

        private ItemAggregate(String name) {
            this.name = name;
        }
    }

    private static class CashierAggregate {
        private long count;
        private BigDecimal total = BigDecimal.ZERO;
        private final Map<String, BigDecimal> methods = new HashMap<>();
    }

    private static class GstAggregate {
        private final String category;
        private final BigDecimal rate;
        private BigDecimal taxable = BigDecimal.ZERO;
        private BigDecimal cgst = BigDecimal.ZERO;
        private BigDecimal sgst = BigDecimal.ZERO;
        private final Set<Long> invoices = new HashSet<>();

        private GstAggregate(String category, BigDecimal rate) {
            this.category = category;
            this.rate = rate;
        }
    }
}
