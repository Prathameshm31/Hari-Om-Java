package com.hariom.enterprise.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class ProductRequest {

    @NotBlank(message = "Product name is required")
    private String productName;

    @NotBlank(message = "Category is required")
    private String category;

    private String brand;

    @NotEmpty(message = "At least one unit is required")
    private List<String> units;

    @NotNull(message = "Price is required")
    @DecimalMin(value = "0.01", message = "Price must be greater than zero")
    private BigDecimal price;

    @NotNull(message = "GST is required")
    @DecimalMin(value = "0.0", message = "GST cannot be negative")
    @DecimalMax(value = "100.0", message = "GST cannot exceed 100%")
    private BigDecimal gst;

    private String imageUrl;

    private String status;
}
