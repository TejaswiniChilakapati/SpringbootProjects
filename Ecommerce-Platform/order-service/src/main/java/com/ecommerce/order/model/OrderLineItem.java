package com.ecommerce.order.model;

import jakarta.persistence.*;
import lombok.Data;

@Data
@Entity
@Table(name = "order_line_items")
public class OrderLineItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String productId;
    private Integer quantity;
    private Double price;
}
