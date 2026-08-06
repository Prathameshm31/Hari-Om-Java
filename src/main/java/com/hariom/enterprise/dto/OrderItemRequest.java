package com.hariom.enterprise.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class OrderItemRequest {
    @NotNull(message = "Product id is required")
    private Long productId;

    @NotBlank(message = "Product name is required")
    private String productName;

    private String brand;

    private String category;

    @NotNull(message = "Quantity is required")
    @Min(value = 1, message = "Quantity must be at least 1")
    private Integer quantity;

    private String unit;

    @NotNull(message = "Price per unit is required")
    private BigDecimal pricePerUnit;

    private BigDecimal discount;

    private BigDecimal gst;
}
