package com.rest.service;

import com.rest.dto.*;
import com.rest.entities.Order;
import com.rest.entities.OrderItem;
import com.rest.entities.RestaurantTable;
import com.rest.repository.OrderRepository;
import com.rest.repository.RestaurantTableRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class OrderService {

    private final OrderRepository orderRepo;
    private final RestaurantTableRepository tableRepository;
    private final MenuInventoryService menuInventoryService;
    private final StockService stockService;
    
    public OrderService(OrderRepository orderRepo, RestaurantTableRepository tableRepository, MenuInventoryService menuInventoryService, InventoryService inventoryService, StockService stockService) {
        this.orderRepo = orderRepo;
        this.tableRepository = tableRepository;
        this.menuInventoryService = menuInventoryService;
        this.stockService = stockService;
    }

    // 🔥 PLACE ORDER
    @Transactional
    public Order placeOrder(PlaceOrderRequest req) {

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
        order.setStatus("PENDING");

        List<OrderItem> items = new ArrayList<>();
        double total = 0;

        for (PlaceOrderRequest.Item i : req.items) {

            OrderItem item = new OrderItem();
            item.setMenuItemId(i.id);
            item.setName(i.name);
            item.setQuantity(i.qty);
            item.setPrice(i.price);
            item.setOrder(order);

            total += i.qty * i.price;
            items.add(item);
        }
        order.setOrderTime(LocalDateTime.now());
        order.setItems(items);
        order.setTotalAmount(total);

        return orderRepo.save(order);
    }

    // 🔥 GET ALL ORDERS
    public List<Order> getAll() {
        return orderRepo.findAll();
    }

    // 🔥 GET BY ID
    public Order getById(Long id) {
        return orderRepo.findById(id).orElse(null);
    }

    // 🔥 UPDATE STATUS

    @Transactional
    public Order updateStatus(Long id, String status,String username) {

        Order order = orderRepo.findById(id).orElse(null);

        if (order != null) {
            order.setStatus(status);
            if (status.equalsIgnoreCase("PAID") && order.getTable() != null) {
                RestaurantTable table = order.getTable();
                table.setStatus("AVAILABLE");
                order.setTable(table);
                tableRepository.save(table);
            }

             orderRepo.save(order);
            if (status.equalsIgnoreCase("PAID")) {
                deduckStockFromOrder(order,username);
            }
        }

        return null;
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
    public void delete(Long id) {
        orderRepo.deleteById(id);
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
        // PREVENT EDITING PAID ORDER
        // ==========================

        if ("PAID".equalsIgnoreCase(order.getStatus())) {
            throw new RuntimeException(
                    "Paid order cannot be modified"
            );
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

            // Free old table
            oldTable.setStatus("AVAILABLE");

            tableRepository.save(oldTable);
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

        double total = 0;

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

            OrderItem item = new OrderItem();

            // This is the MENU ITEM ID
            item.setMenuItemId(i.getId());

            item.setName(i.getName());

            item.setQuantity(i.getQty());

            item.setPrice(i.getPrice());

            item.setOrder(order);

            total +=
                    i.getQty() * i.getPrice();

            items.add(item);
        }

        // ==========================
        // SET UPDATED ITEMS
        // ==========================


        order.getItems().addAll(items);

        // ==========================
        // UPDATE TOTAL
        // ==========================

        order.setTotalAmount(total);

        // ==========================
        // SAVE
        // ==========================

        return orderRepo.save(order);
    }

}