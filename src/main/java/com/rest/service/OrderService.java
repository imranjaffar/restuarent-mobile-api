package com.rest.service;

import com.rest.dto.*;
import com.rest.entities.Order;
import com.rest.entities.OrderItem;
import com.rest.entities.MenuItem;
import com.rest.entities.RestaurantTable;
import com.rest.entities.TaxCategory;
import com.rest.repository.MenuItemRepository;
import com.rest.repository.OrderRepository;
import com.rest.repository.RestaurantTableRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Service
public class OrderService {

    private static final List<String> INACTIVE_ORDER_STATUSES =
            List.of("PAID", "CANCELLED");

    private final OrderRepository orderRepo;
    private final RestaurantTableRepository tableRepository;
    private final MenuItemRepository menuItemRepository;
    private final TaxCategoryService taxCategoryService;
    private final MenuInventoryService menuInventoryService;
    private final StockService stockService;
    
    public OrderService(
            OrderRepository orderRepo,
            RestaurantTableRepository tableRepository,
            MenuItemRepository menuItemRepository,
            TaxCategoryService taxCategoryService,
            MenuInventoryService menuInventoryService,
            InventoryService inventoryService,
            StockService stockService
    ) {
        this.orderRepo = orderRepo;
        this.tableRepository = tableRepository;
        this.menuItemRepository = menuItemRepository;
        this.taxCategoryService = taxCategoryService;
        this.menuInventoryService = menuInventoryService;
        this.stockService = stockService;
    }

    // 🔥 PLACE ORDER
    @Transactional
    public Order placeOrder(PlaceOrderRequest req) {
        if (req.items == null || req.items.isEmpty()) {
            throw new IllegalArgumentException("Order must contain at least one item");
        }

        Order order = new Order();
        if (req.tableId != null) {

            RestaurantTable table =
                    tableRepository.findById(req.tableId)
                            .orElseThrow();

            table.setStatus("OCCUPIED");

            order.setTable(table);

            tableRepository.save(table);
        }


        order.setType(req.type);
        order.setStatus("PLACED");
        order.setKotRevision(1);

        List<OrderItem> items = new ArrayList<>();
        for (PlaceOrderRequest.Item i : req.items) {
            OrderItem item = createTaxedOrderItem(
                    i.id,
                    i.qty,
                    i.customization,
                    order
            );
            items.add(item);
        }
        order.setOrderTime(LocalDateTime.now());
        order.setItems(items);
        updateAmounts(order, items);

        return orderRepo.save(order);
    }

    private OrderItem createTaxedOrderItem(
            Long menuItemId,
            int quantity,
            String customization,
            Order order
    ) {
        if (menuItemId == null || quantity <= 0) {
            throw new IllegalArgumentException("Menu item and a valid quantity are required");
        }

        MenuItem menuItem = menuItemRepository.findById(menuItemId)
                .orElseThrow(() -> new IllegalArgumentException("Menu item not found"));
        TaxCategory taxCategory =
                taxCategoryService.getRequiredActive(menuItem.getTaxCategory());

        BigDecimal unitPrice = BigDecimal.valueOf(menuItem.getPrice())
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal taxableAmount = unitPrice
                .multiply(BigDecimal.valueOf(quantity))
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal taxAmount = taxableAmount
                .multiply(taxCategory.getRate())
                .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
        BigDecimal cgst = taxAmount.divide(new BigDecimal("2"), 2, RoundingMode.HALF_UP);
        BigDecimal sgst = taxAmount.subtract(cgst).setScale(2, RoundingMode.HALF_UP);

        OrderItem item = new OrderItem();
        item.setMenuItemId(menuItem.getId());
        item.setName(menuItem.getName());
        item.setQuantity(quantity);
        item.setPrice(unitPrice.doubleValue());
        item.setCustomization(customization);
        item.setDepartment(menuItem.getDepartment());
        item.setTaxCategory(taxCategory.getName());
        item.setTaxRate(taxCategory.getRate());
        item.setTaxableAmount(taxableAmount);
        item.setTaxAmount(taxAmount);
        item.setCgstAmount(cgst);
        item.setSgstAmount(sgst);
        item.setOrder(order);
        return item;
    }

    private void updateAmounts(Order order, List<OrderItem> items) {
        BigDecimal subtotal = BigDecimal.ZERO;
        BigDecimal totalTax = BigDecimal.ZERO;
        BigDecimal cgst = BigDecimal.ZERO;
        BigDecimal sgst = BigDecimal.ZERO;

        for (OrderItem item : items) {
            subtotal = subtotal.add(item.getTaxableAmount());
            totalTax = totalTax.add(item.getTaxAmount());
            cgst = cgst.add(item.getCgstAmount());
            sgst = sgst.add(item.getSgstAmount());
        }

        order.setSubtotalAmount(subtotal);
        order.setTotalTax(totalTax);
        order.setCgstAmount(cgst);
        order.setSgstAmount(sgst);
        order.setTotalAmount(subtotal.add(totalTax).doubleValue());
    }

    // 🔥 GET ALL ORDERS
    public List<Order> getAll() {
        return orderRepo.findAll();
    }

    @Transactional(readOnly = true)
    public List<Order> getKitchenOrders() {
        List<Order> kitchenOrders = new ArrayList<>(
                orderRepo.findByStatusInOrderByOrderTimeAsc(
                        List.of("PLACED", "PENDING", "PREPARING", "READY")
                )
        );
        kitchenOrders.addAll(
                orderRepo.findByStatusAndKitchenAcknowledgedFalseOrderByOrderTimeAsc(
                        "CANCELLED"
                )
        );
        for (Order order : kitchenOrders) {
            for (OrderItem item : order.getItems()) {
                if (item.getDepartment() == null || item.getDepartment().isBlank()) {
                    item.setDepartment(resolveDepartment(item));
                }
            }
        }
        return kitchenOrders;
    }

    private String resolveDepartment(OrderItem item) {
        if (item.getMenuItemId() == null) return "Unassigned";
        return menuItemRepository.findById(item.getMenuItemId())
                .map(MenuItem::getDepartment)
                .filter(department -> department != null && !department.isBlank())
                .orElse("Unassigned");
    }

    // 🔥 GET BY ID
    public Order getById(Long id) {
        return orderRepo.findById(id).orElse(null);
    }

    @Transactional(readOnly = true)
    public List<Order> getActiveOrdersForTable(Long tableId) {
        return orderRepo.findByTable_IdAndStatusNotInOrderByOrderTimeAsc(
                tableId,
                INACTIVE_ORDER_STATUSES
        );
    }

    // 🔥 UPDATE STATUS

    @Transactional
    public Order updateStatus(Long id, String status, String username) {
        Order order = orderRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Order not found"));
        String nextStatus = status == null ? "" : status.trim().toUpperCase();
        String currentStatus = order.getStatus() == null
                ? ""
                : order.getStatus().trim().toUpperCase();

        if (nextStatus.equals(currentStatus)) {
            return order;
        }

        boolean validTransition =
                ("PLACED".equals(currentStatus) || "PENDING".equals(currentStatus))
                        && "PREPARING".equals(nextStatus)
                || "PREPARING".equals(currentStatus) && "READY".equals(nextStatus)
                || "READY".equals(currentStatus) && "SERVED".equals(nextStatus);

        if (!validTransition) {
            throw new IllegalArgumentException(
                    "Invalid order status transition: " + currentStatus + " to " + nextStatus
            );
        }

        order.setStatus(nextStatus);
        return orderRepo.save(order);
    }

    @Transactional
    public Order cancelOrder(Long id, String reason, String username) {
        Order order = orderRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Order not found"));
        String currentStatus = order.getStatus() == null
                ? ""
                : order.getStatus().trim().toUpperCase();

        if (!Set.of("PLACED", "PENDING", "PREPARING", "READY").contains(currentStatus)) {
            throw new IllegalStateException(
                    "Order can only be cancelled before it is served"
            );
        }
        if (reason == null || reason.trim().isEmpty()) {
            throw new IllegalArgumentException("Cancellation reason is required");
        }

        order.setStatus("CANCELLED");
        order.setKotRevision(order.getKotRevision() + 1);
        order.setKotChangeReason(reason.trim());
        order.setKitchenAcknowledged(false);
        order.setCancelledAt(LocalDateTime.now());
        order.setCancelledBy(username);
        releaseTableIfNoOtherActiveOrders(order);
        return orderRepo.save(order);
    }

    private void releaseTableIfNoOtherActiveOrders(Order order) {
        RestaurantTable table = order.getTable();
        if (table == null) return;

        boolean anotherActiveOrderExists =
                orderRepo.existsByTable_IdAndIdNotAndStatusNotIn(
                        table.getId(),
                        order.getId(),
                        INACTIVE_ORDER_STATUSES
                );
        if (!anotherActiveOrderExists) {
            table.setStatus("AVAILABLE");
            tableRepository.save(table);
        }
    }

    @Transactional
    public void acknowledgeKitchenCancellation(Long id) {
        Order order = orderRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Order not found"));
        if (!"CANCELLED".equalsIgnoreCase(order.getStatus())) {
            throw new IllegalStateException("Only cancelled KOTs can be acknowledged");
        }
        order.setKitchenAcknowledged(true);
        orderRepo.save(order);
    }

    @Transactional
    public Order settleOrder(Long id, String paymentMethod, String username) {
        Order order = orderRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Order not found"));
        if (!"SERVED".equalsIgnoreCase(order.getStatus())) {
            throw new IllegalStateException("Order can only be settled after it is served");
        }

        String normalizedMethod = paymentMethod == null
                ? ""
                : paymentMethod.trim().toUpperCase();
        if (!Set.of("CASH", "UPI", "CARD").contains(normalizedMethod)) {
            throw new IllegalArgumentException("Select a valid payment method");
        }

        order.setStatus("PAID");
        order.setPaymentMethod(normalizedMethod);
        order.setPaidAt(LocalDateTime.now());
        order.setSettledBy(username);
        releaseTableIfNoOtherActiveOrders(order);
        Order settledOrder = orderRepo.save(order);
        deduckStockFromOrder(settledOrder, username);
        return settledOrder;
    }

    private void deduckStockFromOrder(Order order,String username) {
        for (OrderItem item : order.getItems()) {

            List<MenuInventoryResponse> recipe =
                    menuInventoryService.getByMenuItem(item.getMenuItemId());

            for (MenuInventoryResponse ingredient : recipe) {

                BigDecimal qtyToDeduct =
                        ingredient.getQuantityRequired()
                                .multiply(BigDecimal.valueOf(item.getQuantity()));

                StockDeductionRequest request = new StockDeductionRequest();

                request.setInventoryId(ingredient.getInventoryId());
                request.setQuantity(qtyToDeduct);
                request.setOrderId(order.getId());

                stockService.deductStock(request,username);
            }
        }
    }

    // 🔥 DELETE
    @Transactional
    public void delete(Long id) {
        Order order = orderRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Order not found"));
        orderRepo.delete(order);
        releaseTableIfNoOtherActiveOrders(order);
    }
    @Transactional
    public Order updateOrder(
            Long orderId,
            UpdateOrderRequest req,
            String username) {

        // ==========================
        // FIND ORDER
        // ==========================

        Order order = orderRepo.findById(orderId)
                .orElseThrow(() ->
                        new RuntimeException(
                                "Order not found"
                        )
                );

        // ==========================
        String currentStatus = order.getStatus() == null
                ? ""
                : order.getStatus().trim().toUpperCase();
        if (Set.of("SERVED", "PAID", "CANCELLED").contains(currentStatus)) {
            throw new RuntimeException(
                    "Order cannot be modified after it is served or cancelled"
            );
        }

        if (req.getChangeReason() == null || req.getChangeReason().trim().isEmpty()) {
            throw new IllegalArgumentException("Order change reason is required");
        }

        // ==========================
        // VALIDATE ITEMS
        // ==========================

        if (req.getItems() == null ||
                req.getItems().isEmpty()) {

            throw new RuntimeException(
                    "Order must contain at least one item"
            );
        }

        // ==========================
        // UPDATE ORDER TYPE
        // ==========================

        if (req.getType() != null &&
                !req.getType().trim().isEmpty()) {

            order.setType(req.getType());
        }

        // ==========================
        // UPDATE TABLE
        // ==========================

        RestaurantTable oldTable = order.getTable();

        RestaurantTable newTable = null;

        if (req.getTableId() != null) {

            newTable = tableRepository
                    .findById(req.getTableId())
                    .orElseThrow(() ->
                            new RuntimeException(
                                    "Table not found"
                            )
                    );
        }

        // If table has changed
        if (oldTable != null &&
                (newTable == null ||
                        !oldTable.getId()
                                .equals(newTable.getId()))) {

            releaseTableIfNoOtherActiveOrders(order);
        }

        // Assign new table
        if (newTable != null) {

            newTable.setStatus("OCCUPIED");

            tableRepository.save(newTable);

            order.setTable(newTable);

        } else {

            order.setTable(null);
        }

        // ==========================
        // REMOVE OLD ORDER ITEMS
        // ==========================

        order.getItems().clear();

        // ==========================
        // ADD UPDATED ORDER ITEMS
        // ==========================

        List<OrderItem> items = new ArrayList<>();

        for (OrderItemRequest i : req.getItems()){

            if (i.getQty() == null ||
                    i.getQty() <= 0) {

                throw new RuntimeException(
                        "Invalid quantity for item"
                );
            }

            if (i.getPrice() == null ||
                    i.getPrice() < 0) {

                throw new RuntimeException(
                        "Invalid price for item"
                );
            }

            items.add(createTaxedOrderItem(
                    i.getId(),
                    i.getQty(),
                    i.getCustomization(),
                    order
            ));
        }

        // ==========================
        // SET UPDATED ITEMS
        // ==========================


        order.getItems().addAll(items);

        // ==========================
        // UPDATE TOTAL
        // ==========================

        updateAmounts(order, items);
        order.setKotRevision(order.getKotRevision() + 1);
        order.setKotChangeReason(req.getChangeReason().trim());
        order.setKitchenAcknowledged(false);

        // ==========================
        // SAVE
        // ==========================

        return orderRepo.save(order);
    }

}