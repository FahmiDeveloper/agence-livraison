package com.colisflow.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "zones")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Zone {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String name;

    @Column(nullable = false, length = 80)
    private String region;

    @Column(name = "standard_delivery_fee", nullable = false, precision = 10, scale = 3)
    @Builder.Default
    private BigDecimal standardDeliveryFee = new BigDecimal("7.000");

    @Column(name = "standard_return_fee", nullable = false, precision = 10, scale = 3)
    @Builder.Default
    private BigDecimal standardReturnFee = new BigDecimal("3.000");

    @Column(name = "estimated_hours", nullable = false)
    @Builder.Default
    private Integer estimatedHours = 24;

    @Column(nullable = false)
    @Builder.Default
    private boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        this.createdAt = Instant.now();
    }
}
