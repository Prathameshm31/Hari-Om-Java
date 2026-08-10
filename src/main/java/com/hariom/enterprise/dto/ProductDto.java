package com.hariom.enterprise.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
public class ProductDto {
    private Long id;
    private String productName;
    private String description;
    private BigDecimal price;
    private Integer quantity;
    private String imageUrl;
    private String category;
    private String brand;
    private String unit;
    private List<String> units;
    private BigDecimal gst;
    private String status;
    private String createdDate;
}
