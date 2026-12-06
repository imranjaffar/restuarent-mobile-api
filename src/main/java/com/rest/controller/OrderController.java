package com.rest.controller;

import com.rest.dto.CancelOrderRequest;
import com.rest.dto.DepartmentKotPrintResult;
import com.rest.dto.PlaceOrderRequest;
import com.rest.dto.SettleOrderRequest;
import com.rest.dto.UpdateOrderRequest;
import com.rest.dto.UpdateStatusRequest;

import com.rest.entities.Order;
import com.rest.repository.OrderRepository;
import com.rest.service.DepartmentKotPrintingService;
import com.rest.service.OrderService;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/orders")
@CrossOrigin("*")
public class OrderController {

    private final OrderService service;

    private final OrderRepository orderRepo;
    private final DepartmentKotPrintingService kotPrintingService;


    public OrderController(
            OrderService service,
            OrderRepository orderRepo,
            DepartmentKotPrintingService kotPrintingService
    ) {
        this.service = service;
        this.orderRepo = orderRepo;
        this.kotPrintingService = kotPrintingService;
    }

    @GetMapping
    public List<Order> getOrders(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {

//        Pageable pageable =
//                PageRequest.of(page, size);

        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(Sort.Direction.DESC, "orderTime")
        );

        return orderRepo
                .findAll(pageable)
                .getContent();
    }

    @GetMapping("/kitchen")
    public List<Order> getKitchenOrders() {
        return service.getKitchenOrders();
    }

    @GetMapping("/table/{tableId}/active")
    public List<Order> getActiveOrdersForTable(
            @PathVariable Long tableId
    ) {
        return service.getActiveOrdersForTable(tableId);
    }

    // 🔥 PLACE ORDER
    @PostMapping("/place")
    public Order placeOrder(@RequestBody PlaceOrderRequest req) {

        return service.placeOrder(req);
    }



    // 🔥 GET BY ID
    @GetMapping("/{id}")
    public Order getById(@PathVariable Long id) {
        return service.getById(id);
    }

    @PostMapping("/{id}/print-kot")
    public List<DepartmentKotPrintResult> printKot(
            @PathVariable Long id,
            @RequestParam(required = false) String department,
            @RequestParam(defaultValue = "false") boolean manual
    ) {
        return kotPrintingService.printOrder(id, department, manual);
    }

    // 🔥 UPDATE STATUS
    @PostMapping("/status")
    public Order updateStatus(@RequestBody UpdateStatusRequest req, Authentication authentication) {

        return service.updateStatus(req.getId(), req.getStatus(),authentication.getName());
    }

    @PostMapping("/{id}/cancel")
    public Order cancelOrder(
            @PathVariable Long id,
            @RequestBody CancelOrderRequest req,
            Authentication authentication
    ) {
        return service.cancelOrder(id, req.getReason(), authentication.getName());
    }

    @PostMapping("/{id}/kitchen-acknowledge")
    public void acknowledgeKitchenCancellation(@PathVariable Long id) {
        service.acknowledgeKitchenCancellation(id);
    }

    @PostMapping("/{id}/settle")
    public Order settleOrder(
            @PathVariable Long id,
            @RequestBody SettleOrderRequest req,
            Authentication authentication
    ) {
        return service.settleOrder(id, req.getPaymentMethod(), authentication.getName());
    }

    // 🔥 DELETE
    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }


    @PutMapping("/{id}")
    public Order updateOrder(
            @PathVariable Long id,
            @RequestBody UpdateOrderRequest req,
            Authentication authentication) {

        return service.updateOrder(
                id,
                req,
                authentication.getName()
        );
    }

}