package com.hariom.enterprise.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "orders")
public class Order {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String orderNumber;

    private String invoiceNumber;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "retailer_id")
    private Retailer retailer;

    @Column(nullable = false)
    private String customerName;

    @Column(length = 1000)
    private String productName;

    @Column(nullable = false, precision = 18, scale = 2)
    private BigDecimal amount;

    @Builder.Default
    @Column(precision = 18, scale = 2)
    private BigDecimal discount = BigDecimal.ZERO;

    @Builder.Default
    @Column(precision = 18, scale = 2)
    private BigDecimal gst = BigDecimal.ZERO;

    @Column(precision = 18, scale = 2)
    private BigDecimal finalAmount;

    @Builder.Default
    private Integer totalQuantity = 0;

    @Builder.Default
    private Integer rewardPointsEarned = 0;

    @Column(nullable = false)
    private String status;

    private String paymentStatus;

    private String deliveryStatus;

    private String paymentMethod;

    private String salesRepresentative;

    @Column(length = 1000)
    private String deliveryAddress;

    @Column(length = 1000)
    private String remarks;

    @Column(length = 1000)
    private String rejectionReason;

    private String approvedBy;

    private String rejectedBy;

    private LocalDateTime approvedDate;

    private LocalDateTime rejectedDate;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime orderDate;

    private LocalDate deliveryDate;

    @UpdateTimestamp
    private LocalDateTime updatedDate;

    @Builder.Default
    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<OrderItem> items = new ArrayList<>();

    @Builder.Default
    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Payment> payments = new ArrayList<>();
}
