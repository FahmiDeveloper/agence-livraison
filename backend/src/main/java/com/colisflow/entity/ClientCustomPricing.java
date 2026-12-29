package com.colisflow.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "client_custom_pricing", uniqueConstraints = {
    @UniqueConstraint(name = "uq_client_zone_pricing", columnNames = {"client_id", "zone_id"})
})
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class ClientCustomPricing {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "client_id", nullable = false)
    private User client;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "zone_id", nullable = false)
    private Zone zone;

    @Column(name = "delivery_fee", nullable = false, precision = 10, scale = 3)
    private BigDecimal deliveryFee;

    @Column(name = "return_fee", nullable = false, precision = 10, scale = 3)
    private BigDecimal returnFee;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = Instant.now();
    }
}
