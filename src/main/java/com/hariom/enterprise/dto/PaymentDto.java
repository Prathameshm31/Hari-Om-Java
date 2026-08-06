package com.hariom.enterprise.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class PaymentDto {
    private Long id;
    private BigDecimal amount;
    private String method;
    private String status;
    private String transactionId;
    private String paymentDate;
}
