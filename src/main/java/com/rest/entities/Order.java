package com.rest.entities;

import com.fasterxml.jackson.annotation.JsonManagedReference;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "orders")
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;


    private String type;

    private LocalDateTime orderTime;

    private String status; // PLACED, PREPARING, READY, SERVED, PAID, CANCELLED

    private double totalAmount;

    private String paymentMethod;

    private LocalDateTime paidAt;

    private String settledBy;

    private LocalDateTime cancelledAt;

    private String cancelledBy;

    @Column(precision = 19, scale = 2)
    private BigDecimal subtotalAmount = BigDecimal.ZERO;

    @Column(precision = 19, scale = 2)
    private BigDecimal totalTax = BigDecimal.ZERO;

    @Column(precision = 19, scale = 2)
    private BigDecimal cgstAmount = BigDecimal.ZERO;

    @Column(precision = 19, scale = 2)
    private BigDecimal sgstAmount = BigDecimal.ZERO;

    private Integer kotRevision = 1;

    private String kotChangeReason;

    private Boolean kitchenAcknowledged = false;

    // =========================
    // RELATIONSHIP FIXED
    // =========================
    @OneToMany(
            mappedBy = "order",
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    @JsonManagedReference
    private List<OrderItem> items = new ArrayList<>();


    @ManyToOne
    @JoinColumn(name = "table_id")
    @JsonManagedReference
    private RestaurantTable table;

    // =========================
    // GETTERS & SETTERS
    // =========================

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }



    public LocalDateTime getOrderTime() {
        return orderTime;
    }

    public void setOrderTime(LocalDateTime orderTime) {
        this.orderTime = orderTime;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public double getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(double totalAmount) {
        this.totalAmount = totalAmount;
    }

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(String paymentMethod) {
        this.paymentMethod = paymentMethod;
    }

    public LocalDateTime getPaidAt() {
        return paidAt;
    }

    public void setPaidAt(LocalDateTime paidAt) {
        this.paidAt = paidAt;
    }

    public String getSettledBy() {
        return settledBy;
    }

    public void setSettledBy(String settledBy) {
        this.settledBy = settledBy;
    }

    public LocalDateTime getCancelledAt() {
        return cancelledAt;
    }

    public void setCancelledAt(LocalDateTime cancelledAt) {
        this.cancelledAt = cancelledAt;
    }

    public String getCancelledBy() {
        return cancelledBy;
    }

    public void setCancelledBy(String cancelledBy) {
        this.cancelledBy = cancelledBy;
    }

    public BigDecimal getSubtotalAmount() {
        return subtotalAmount == null ? BigDecimal.ZERO : subtotalAmount;
    }

    public void setSubtotalAmount(BigDecimal subtotalAmount) {
        this.subtotalAmount = subtotalAmount;
    }

    public BigDecimal getTotalTax() {
        return totalTax == null ? BigDecimal.ZERO : totalTax;
    }

    public void setTotalTax(BigDecimal totalTax) {
        this.totalTax = totalTax;
    }

    public BigDecimal getCgstAmount() {
        return cgstAmount == null ? BigDecimal.ZERO : cgstAmount;
    }

    public void setCgstAmount(BigDecimal cgstAmount) {
        this.cgstAmount = cgstAmount;
    }

    public BigDecimal getSgstAmount() {
        return sgstAmount == null ? BigDecimal.ZERO : sgstAmount;
    }

    public void setSgstAmount(BigDecimal sgstAmount) {
        this.sgstAmount = sgstAmount;
    }

    public int getKotRevision() {
        return kotRevision == null ? 1 : kotRevision;
    }

    public void setKotRevision(Integer kotRevision) {
        this.kotRevision = kotRevision;
    }

    public String getKotChangeReason() {
        return kotChangeReason;
    }

    public void setKotChangeReason(String kotChangeReason) {
        this.kotChangeReason = kotChangeReason;
    }

    public boolean getKitchenAcknowledged() {
        return Boolean.TRUE.equals(kitchenAcknowledged);
    }

    public void setKitchenAcknowledged(Boolean kitchenAcknowledged) {
        this.kitchenAcknowledged = kitchenAcknowledged;
    }

    public List<OrderItem> getItems() {
        return items;
    }

    public void setItems(List<OrderItem> items) {
        this.items = items;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public RestaurantTable getTable() {
        return table;
    }

    public void setTable(RestaurantTable table) {
        this.table = table;
    }
}