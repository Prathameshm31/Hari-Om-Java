package com.hariom.enterprise.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "password_reset_tokens")
public class PasswordResetToken {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long userId;

    @Column(nullable = false)
    private String otpHash;

    @Column(unique = true)
    private String resetToken;

    @Column(nullable = false)
    private LocalDateTime otpExpiryTime;

    private LocalDateTime tokenExpiryTime;

    @Builder.Default
    private Boolean used = false;

    @Builder.Default
    private Integer resendAttempts = 0;

    private LocalDateTime lastSentAt;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdDate;
}
