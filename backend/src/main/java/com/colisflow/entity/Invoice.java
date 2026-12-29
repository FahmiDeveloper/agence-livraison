package com.colisflow.entity;

import com.colisflow.entity.enums.InvoiceStatus;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "invoices")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Invoice {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "invoice_number", nullable = false, unique = true, length = 40)
    private String invoiceNumber;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "client_id", nullable = false)
    private User client;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by_id", nullable = false)
    private User createdBy;

    @Column(name = "period_start", nullable = false)
    private LocalDate periodStart;

    @Column(name = "period_end", nullable = false)
    private LocalDate periodEnd;

    @Column(name = "total_delivered_count", nullable = false)
    @Builder.Default
    private Integer totalDeliveredCount = 0;

    @Column(name = "total_returned_count", nullable = false)
    @Builder.Default
    private Integer totalReturnedCount = 0;

    @Column(name = "total_cod_collected", nullable = false, precision = 12, scale = 3)
    @Builder.Default
    private BigDecimal totalCodCollected = BigDecimal.ZERO;

    @Column(name = "total_delivery_fees", nullable = false, precision = 12, scale = 3)
    @Builder.Default
    private BigDecimal totalDeliveryFees = BigDecimal.ZERO;

    @Column(name = "total_return_fees", nullable = false, precision = 12, scale = 3)
    @Builder.Default
    private BigDecimal totalReturnFees = BigDecimal.ZERO;

    @Column(name = "net_payable", nullable = false, precision = 12, scale = 3)
    @Builder.Default
    private BigDecimal netPayable = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private InvoiceStatus status = InvoiceStatus.ISSUED;

    @Column(name = "paid_at")
    private Instant paidAt;

    @Column(name = "payment_reference", length = 100)
    private String paymentReference;

    @Column(columnDefinition = "TEXT")
    private String notes;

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
