package com.hariom.enterprise.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "retailer_addresses")
public class RetailerAddress {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "retailer_id", nullable = false)
    private Retailer retailer;

    @Enumerated(EnumType.STRING)
    @Builder.Default
    @Column(nullable = false)
    private AddressType addressType = AddressType.DELIVERY;

    @Column(length = 1000)
    private String addressLine;

    private String city;

    private String state;

    private String pincode;

    @Builder.Default
    private Boolean isDefault = false;
}
