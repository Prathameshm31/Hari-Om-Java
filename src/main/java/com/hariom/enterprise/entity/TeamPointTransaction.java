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
@Table(name = "team_point_transactions")
public class TeamPointTransaction {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "team_id", nullable = false)
    private Team team;

    @Column(nullable = false)
    private Integer previousPoints;

    @Column(nullable = false)
    private Integer updatedPoints;

    @Column(nullable = false)
    private Integer difference;

    @Column(nullable = false)
    private String reason;

    private String updatedBy;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime dateTime;
}
