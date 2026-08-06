package com.hariom.enterprise.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
public class OrderDetailDto {
    private Long id;
    private String orderNumber;
    private String invoiceNumber;
    private String orderDate;
    private String deliveryDate;
    private String deliveryAddress;
    private String status;
    private String paymentStatus;
    private String deliveryStatus;
    private String paymentMethod;
    private String salesRepresentative;
    private Integer totalQuantity;
    private BigDecimal totalAmount;
    private BigDecimal discount;
    private BigDecimal gst;
    private BigDecimal finalAmount;
    private Integer rewardPointsEarned;
    private Long retailerId;
    private String retailerName;
    private String shopName;
    private String retailerMobile;
    private String retailerEmail;
    private String retailerAddress;
    private String remarks;
    private String rejectionReason;
    private String approvedBy;
    private String rejectedBy;
    private String approvedDate;
    private String rejectedDate;
    private List<OrderItemDto> items;
    private List<PaymentDto> payments;
}
