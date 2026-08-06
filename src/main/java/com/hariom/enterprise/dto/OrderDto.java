package com.hariom.enterprise.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class OrderDto {
    private Long id;
    private String orderNumber;
    private String invoiceNumber;
    private String orderDate;
    private String deliveryDate;
    private Integer totalQuantity;
    private BigDecimal totalAmount;
    private BigDecimal discount;
    private BigDecimal gst;
    private BigDecimal finalAmount;
    private Integer rewardPointsEarned;
    private String status;
    private String paymentStatus;
    private String deliveryStatus;
    private String paymentMethod;
    private String salesRepresentative;
    private Long retailerId;
    private String retailerName;
    private String shopName;
    private String mobileNumber;
    private String deliveryAddress;
    private String remarks;
    private String rejectionReason;
    private String approvedBy;
    private String rejectedBy;
    private String approvedDate;
    private String rejectedDate;
    private Integer itemCount;
    private String productName;
    private String category;
    private String brand;
    private String unit;
    private BigDecimal pricePerUnit;
}
