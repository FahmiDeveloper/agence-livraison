package com.colisflow.entity;

import com.colisflow.entity.enums.ParcelStatus;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "parcels")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Parcel {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tracking_code", nullable = false, unique = true, length = 40)
    private String trackingCode;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "client_id", nullable = false)
    private User client;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "courier_id")
    private User courier;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pickup_address_id")
    private PickupAddress pickupAddress;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "zone_id", nullable = false)
    private Zone zone;

    @Column(name = "city_governorate", nullable = false, length = 100)
    private String cityGovernorate;

    @Column(name = "recipient_name", nullable = false, length = 150)
    private String recipientName;

    @Column(name = "recipient_phone", nullable = false, length = 30)
    private String recipientPhone;

    @Column(name = "recipient_alt_phone", length = 30)
    private String recipientAltPhone;

    @Column(name = "delivery_address", nullable = false, length = 255)
    private String deliveryAddress;

    @Column(name = "cod_amount", nullable = false, precision = 10, scale = 3)
    @Builder.Default
    private BigDecimal codAmount = BigDecimal.ZERO;

    @Column(name = "delivery_fee", nullable = false, precision = 10, scale = 3)
    @Builder.Default
    private BigDecimal deliveryFee = new BigDecimal("7.000");

    @Column(name = "return_fee", nullable = false, precision = 10, scale = 3)
    @Builder.Default
    private BigDecimal returnFee = new BigDecimal("3.000");

    @Column(name = "net_amount", nullable = false, precision = 10, scale = 3)
    @Builder.Default
    private BigDecimal netAmount = BigDecimal.ZERO;

    @Column(name = "weight_kg", nullable = false, precision = 6, scale = 2)
    @Builder.Default
    private BigDecimal weightKg = new BigDecimal("1.00");

    @Column(length = 255)
    private String description;

    @Column(name = "is_fragile", nullable = false)
    @Builder.Default
    private boolean fragile = false;

    @Column(name = "is_openable", nullable = false)
    @Builder.Default
    private boolean openable = false;

    @Column(columnDefinition = "TEXT")
    private String notes;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    @Builder.Default
    private ParcelStatus status = ParcelStatus.EN_ATTENTE;

    @Column(name = "rescheduled_date")
    private LocalDate rescheduledDate;

    @Column(name = "failure_reason", length = 255)
    private String failureReason;

    @Column(name = "attempt_count", nullable = false)
    @Builder.Default
    private Integer attemptCount = 0;

    @Column(name = "batch_code", length = 60)
    private String batchCode;

    @Column(name = "picked_up_at")
    private Instant pickedUpAt;

    @Column(name = "received_at_hub_at")
    private Instant receivedAtHubAt;

    @Column(name = "assigned_at")
    private Instant assignedAt;

    @Column(name = "delivered_at")
    private Instant deliveredAt;

    @Column(name = "returned_at")
    private Instant returnedAt;

    @Column(name = "paid_at")
    private Instant paidAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "invoice_id")
    private Invoice invoice;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reconciliation_id")
    private CashReconciliation reconciliation;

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
