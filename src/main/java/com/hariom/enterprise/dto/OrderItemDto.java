package com.hariom.enterprise.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class OrderItemDto {
    private Long id;
    private Long productId;
    private String productName;
    private String brand;
    private String category;
    private Integer quantity;
    private String unit;
    private BigDecimal pricePerUnit;
    private BigDecimal discount;
    private BigDecimal gst;
    private BigDecimal totalAmount;
    private String productImageUrl;
}
