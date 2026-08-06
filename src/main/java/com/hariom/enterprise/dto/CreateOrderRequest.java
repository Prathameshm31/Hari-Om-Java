package com.hariom.enterprise.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class CreateOrderRequest {
    @NotBlank(message = "Customer name is required")
    private String customerName;

    @NotNull(message = "Items are required")
    private List<OrderItemRequest> items;

    private LocalDate deliveryDate;

    private LocalDateTime orderDate;

    @NotBlank(message = "Delivery address is required")
    private String deliveryAddress;

    private String remarks;

    private String paymentMethod;

    private String salesRepresentative;

    private String status;

    private String paymentStatus;

    private String deliveryStatus;
}
