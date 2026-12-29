package com.colisflow.dto;

import com.colisflow.entity.enums.InvoiceStatus;
import com.colisflow.entity.enums.PickupStatus;
import com.colisflow.entity.enums.ReconciliationStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public final class OperationsDtos {
    private OperationsDtos() {}

    // --- Pick-up Requests ---
    public record CreatePickupRequest(
            Long pickupAddressId,
            LocalDate requestedDate,
            Integer parcelCount,
            String notes
    ) {}

    public record AssignPickupRequest(
            @NotNull Long courierId
    ) {}

    public record PickupResponse(
            Long id,
            String code,
            Long clientId,
            String clientName,
            String clientCompany,
            String clientPhone,
            Long pickupAddressId,
            String addressLabel,
            String addressText,
            String cityGovernorate,
            Long assignedCourierId,
            String assignedCourierName,
            LocalDate requestedDate,
            Integer parcelCount,
            String notes,
            PickupStatus status,
            Instant collectedAt,
            Instant createdAt
    ) {}

    // --- Cash Reconciliation ---
    public record CourierCashSummary(
            Long courierId,
            String courierName,
            String courierPhone,
            String assignedZone,
            int unReconciledDeliveredCount,
            BigDecimal expectedCashInHand,
            int activeDeliveryCount,
            int todayDeliveredCount,
            BigDecimal todayCollectedAmount
    ) {}

    public record CreateReconciliationRequest(
            @NotNull Long courierId,
            @NotNull @DecimalMin("0.0") BigDecimal remittedAmount,
            String notes
    ) {}

    public record ReconciliationResponse(
            Long id,
            String reference,
            Long courierId,
            String courierName,
            Long agentId,
            String agentName,
            LocalDate reconciliationDate,
            Integer parcelCount,
            BigDecimal expectedAmount,
            BigDecimal remittedAmount,
            BigDecimal discrepancyAmount,
            ReconciliationStatus status,
            String notes,
            Instant createdAt
    ) {}

    // --- Invoices / Client Payouts ---
    public record GenerateInvoiceRequest(
            @NotNull Long clientId,
            LocalDate periodStart,
            LocalDate periodEnd,
            String notes
    ) {}

    public record MarkInvoicePaidRequest(
            String paymentReference,
            String notes
    ) {}

    public record ClientBalanceSummary(
            Long clientId,
            String clientName,
            String companyName,
            String rib,
            String bankName,
            int pendingDeliveredCount,
            int pendingReturnedCount,
            BigDecimal pendingCodTotal,
            BigDecimal pendingDeliveryFees,
            BigDecimal pendingReturnFees,
            BigDecimal pendingNetPayable,
            BigDecimal totalAlreadyPaid
    ) {}

    public record InvoiceResponse(
            Long id,
            String invoiceNumber,
            Long clientId,
            String clientName,
            String clientCompany,
            String clientRib,
            String clientBankName,
            String createdByName,
            LocalDate periodStart,
            LocalDate periodEnd,
            Integer totalDeliveredCount,
            Integer totalReturnedCount,
            BigDecimal totalCodCollected,
            BigDecimal totalDeliveryFees,
            BigDecimal totalReturnFees,
            BigDecimal netPayable,
            InvoiceStatus status,
            Instant paidAt,
            String paymentReference,
            String notes,
            Instant createdAt,
            List<InvoiceLineItem> items
    ) {}

    public record InvoiceLineItem(
            String trackingCode,
            String recipientName,
            String cityGovernorate,
            String status,
            BigDecimal codAmount,
            BigDecimal feeApplied,
            BigDecimal netLineAmount
    ) {}

    // --- Dashboards ---
    public record AdminDashboardStats(
            long totalParcels,
            long pendingParcels,
            long pickedUpParcels,
            long atHubParcels,
            long inDeliveryParcels,
            long postponedParcels,
            long unreachableParcels,
            long deliveredParcels,
            long returnInProgressParcels,
            long returnedParcels,
            long paidParcels,
            long pendingPickups,
            long pendingClientApprovals,
            long activeCouriers,
            long activeClients,
            BigDecimal totalRevenueFees,
            BigDecimal totalCodDelivered,
            BigDecimal cashInCouriersHands,
            BigDecimal netPendingToClients,
            double deliverySuccessRate,
            double avgDeliveryHours,
            Map<String, Long> statusBreakdown,
            List<CourierPerformance> courierPerformance,
            List<ZonePerformance> zonePerformance,
            List<DailyMetric> dailyTrend
    ) {}

    public record CourierPerformance(
            Long courierId,
            String courierName,
            String assignedZone,
            long totalAssigned,
            long delivered,
            long returned,
            double successRate,
            BigDecimal cashCollected
    ) {}

    public record ZonePerformance(
            String zoneName,
            String region,
            long totalParcels,
            long delivered,
            long returned,
            double successRate,
            BigDecimal revenueFees
    ) {}

    public record DailyMetric(
            String date,
            long created,
            long delivered,
            BigDecimal revenue
    ) {}

    public record ClientDashboardStats(
            long totalParcels,
            long pendingParcels,
            long inTransitParcels,
            long postponedParcels,
            long deliveredParcels,
            long returnedParcels,
            long paidParcels,
            double deliverySuccessRate,
            BigDecimal pendingCodBalance,
            BigDecimal totalFeesPending,
            BigDecimal pendingNetPayable,
            BigDecimal totalPaidOut,
            Map<String, Long> statusBreakdown,
            List<DailyMetric> dailyTrend
    ) {}

    public record AuditLogResponse(
            Long id,
            String actorEmail,
            String actorRole,
            String action,
            String entityType,
            String entityId,
            String details,
            Instant createdAt
    ) {}
}
