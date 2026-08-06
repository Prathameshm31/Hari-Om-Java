package com.hariom.enterprise.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class FrequentProductDto {
    private Long productId;
    private String name;
    private String brand;
    private String category;
    private String image;
    private Integer totalQuantity;
    private BigDecimal totalAmount;
    private String lastPurchasedDate;
}
