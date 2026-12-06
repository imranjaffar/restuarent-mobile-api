package com.rest.dto;

import lombok.Data;

import java.util.List;

@Data
public class UpdateOrderRequest {

    private String type;

    private Long tableId;

    private List<OrderItemRequest> items;

    private String changeReason;
}