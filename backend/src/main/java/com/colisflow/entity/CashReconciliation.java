package com.colisflow.entity;

import com.colisflow.entity.enums.ReconciliationStatus;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "cash_reconciliations")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class CashReconciliation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 40)
    private String reference;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "courier_id", nullable = false)
    private User courier;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "agent_id", nullable = false)
    private User agent;

    @Column(name = "reconciliation_date", nullable = false)
    private LocalDate reconciliationDate;

    @Column(name = "parcel_count", nullable = false)
    @Builder.Default
    private Integer parcelCount = 0;

    @Column(name = "expected_amount", nullable = false, precision = 12, scale = 3)
    @Builder.Default
    private BigDecimal expectedAmount = BigDecimal.ZERO;

    @Column(name = "remitted_amount", nullable = false, precision = 12, scale = 3)
    @Builder.Default
    private BigDecimal remittedAmount = BigDecimal.ZERO;

    @Column(name = "discrepancy_amount", nullable = false, precision = 12, scale = 3)
    @Builder.Default
    private BigDecimal discrepancyAmount = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ReconciliationStatus status;

    @Column(columnDefinition = "TEXT")
    private String notes;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        this.createdAt = Instant.now();
    }
}
