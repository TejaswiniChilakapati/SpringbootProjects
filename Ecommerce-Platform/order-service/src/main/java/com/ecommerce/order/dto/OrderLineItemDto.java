package com.ecommerce.order.dto;

import lombok.Data;

@Data
public class OrderLineItemDto {
    private String productId;
    private Integer quantity;
    private Double price;
}
