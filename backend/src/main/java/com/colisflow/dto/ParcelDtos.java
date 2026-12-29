package com.colisflow.dto;

import com.colisflow.entity.enums.ParcelStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class ParcelDtos {
    private ParcelDtos() {}

    public record CreateParcelRequest(
            @NotBlank String recipientName,
            @NotBlank String recipientPhone,
            String recipientAltPhone,
            @NotBlank String deliveryAddress,
            @NotNull Long zoneId,
            Long pickupAddressId,
            @NotNull @DecimalMin("0.0") BigDecimal codAmount,
            @DecimalMin("0.01") BigDecimal weightKg,
            String description,
            boolean fragile,
            boolean openable,
            String notes,
            Long clientId // Admin/Agent may specify client
    ) {}

    public record UpdateParcelRequest(
            @NotBlank String recipientName,
            @NotBlank String recipientPhone,
            String recipientAltPhone,
            @NotBlank String deliveryAddress,
            Long zoneId,
            BigDecimal codAmount,
            BigDecimal weightKg,
            String description,
            Boolean fragile,
            Boolean openable,
            String notes
    ) {}

    public record UpdateStatusRequest(
            @NotNull ParcelStatus status,
            String note,
            String reason,
            LocalDate rescheduledDate,
            String location
    ) {}

    public record AssignCourierRequest(
            @NotNull Long courierId,
            @NotNull List<Long> parcelIds,
            String note
    ) {}

    public record ScanRequest(
            @NotBlank String trackingCode,
            String action, // HUB_RECEIVE, PICKUP, OUT_FOR_DELIVERY, DELIVER, RETURN_DEPOT
            String note
    ) {}

    public record ScanResponse(
            boolean success,
            String message,
            ParcelResponse parcel
    ) {}

    public record StatusHistoryResponse(
            Long id,
            ParcelStatus previousStatus,
            ParcelStatus newStatus,
            String newStatusLabel,
            String actorName,
            String actorRole,
            String note,
            String reason,
            LocalDate rescheduledDate,
            String location,
            Instant createdAt
    ) {}

    public record ParcelResponse(
            Long id,
            String trackingCode,
            Long clientId,
            String clientName,
            String clientCompany,
            String clientPhone,
            Long courierId,
            String courierName,
            String courierPhone,
            Long pickupAddressId,
            String pickupAddressLabel,
            String pickupAddressText,
            Long zoneId,
            String zoneName,
            String zoneRegion,
            String cityGovernorate,
            String recipientName,
            String recipientPhone,
            String recipientAltPhone,
            String deliveryAddress,
            BigDecimal codAmount,
            BigDecimal deliveryFee,
            BigDecimal returnFee,
            BigDecimal netAmount,
            BigDecimal weightKg,
            String description,
            boolean fragile,
            boolean openable,
            String notes,
            ParcelStatus status,
            String statusLabel,
            LocalDate rescheduledDate,
            String failureReason,
            Integer attemptCount,
            String batchCode,
            Instant pickedUpAt,
            Instant receivedAtHubAt,
            Instant assignedAt,
            Instant deliveredAt,
            Instant returnedAt,
            Instant paidAt,
            Long invoiceId,
            Long reconciliationId,
            Instant createdAt,
            Instant updatedAt,
            List<StatusHistoryResponse> history
    ) {}

    public record PublicTrackingResponse(
            String trackingCode,
            ParcelStatus status,
            String statusLabel,
            String cityGovernorate,
            String senderDisplayName,
            BigDecimal codAmount,
            boolean fragile,
            boolean openable,
            LocalDate rescheduledDate,
            Instant createdAt,
            Instant updatedAt,
            Instant deliveredAt,
            List<PublicTrackingEvent> events
    ) {}

    public record PublicTrackingEvent(
            ParcelStatus status,
            String statusLabel,
            String note,
            String location,
            LocalDate rescheduledDate,
            Instant timestamp
    ) {}

    public record BulkImportResult(
            String batchCode,
            int totalRows,
            int importedCount,
            int errorCount,
            List<String> errors,
            List<ParcelResponse> createdParcels
    ) {}
}
