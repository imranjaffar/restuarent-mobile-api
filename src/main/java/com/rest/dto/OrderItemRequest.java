package com.rest.dto;

import lombok.Data;

@Data
public class OrderItemRequest {

    private Long id;

    private String name;

    private Double price;

    private Integer qty;

    private String customization;
}