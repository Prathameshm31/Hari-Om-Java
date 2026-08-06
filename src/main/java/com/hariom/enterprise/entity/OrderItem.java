package com.hariom.enterprise.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "order_items")
public class OrderItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @Column(name = "product_id")
    private Long productId;

    @Column(nullable = false)
    private String productName;

    private String brand;

    private String category;

    @Column(nullable = false)
    private Integer quantity;

    private String unit;

    @Column(precision = 18, scale = 2)
    private BigDecimal pricePerUnit;

    @Builder.Default
    @Column(precision = 18, scale = 2)
    private BigDecimal discount = BigDecimal.ZERO;

    @Builder.Default
    @Column(precision = 18, scale = 2)
    private BigDecimal gst = BigDecimal.ZERO;

    @Column(precision = 18, scale = 2)
    private BigDecimal totalAmount;

    @Column(length = 1000)
    private String productImageUrl;
}
