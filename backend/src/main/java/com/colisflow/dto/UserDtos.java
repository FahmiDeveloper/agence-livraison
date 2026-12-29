package com.colisflow.dto;

import com.colisflow.entity.enums.Role;
import com.colisflow.entity.enums.UserStatus;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public final class UserDtos {
    private UserDtos() {}

    public record CreateUserRequest(
            @NotBlank @Email String email,
            @NotBlank @Size(min = 6, max = 100) String password,
            @NotBlank String fullName,
            @NotBlank String phone,
            @NotNull Role role,
            UserStatus status,
            String companyName,
            String taxId,
            String rib,
            String bankName,
            String assignedZone,
            String vehicleInfo,
            boolean vip
    ) {}

    public record UpdateUserRequest(
            @NotBlank String fullName,
            @NotBlank String phone,
            Role role,
            UserStatus status,
            String companyName,
            String taxId,
            String rib,
            String bankName,
            String assignedZone,
            String vehicleInfo,
            Boolean vip
    ) {}

    public record PickupAddressRequest(
            @NotBlank String label,
            @NotBlank String address,
            @NotBlank String cityGovernorate,
            String postalCode,
            String contactName,
            String contactPhone,
            boolean defaultAddress
    ) {}

    public record PickupAddressResponse(
            Long id,
            Long clientId,
            String label,
            String address,
            String cityGovernorate,
            String postalCode,
            String contactName,
            String contactPhone,
            boolean defaultAddress
    ) {}

    public record ZoneRequest(
            @NotBlank String name,
            @NotBlank String region,
            @NotNull BigDecimal standardDeliveryFee,
            @NotNull BigDecimal standardReturnFee,
            @NotNull Integer estimatedHours,
            boolean active
    ) {}

    public record ZoneResponse(
            Long id,
            String name,
            String region,
            BigDecimal standardDeliveryFee,
            BigDecimal standardReturnFee,
            Integer estimatedHours,
            boolean active
    ) {}

    public record CustomPricingRequest(
            @NotNull Long clientId,
            @NotNull Long zoneId,
            @NotNull BigDecimal deliveryFee,
            @NotNull BigDecimal returnFee
    ) {}

    public record CustomPricingResponse(
            Long id,
            Long clientId,
            String clientName,
            Long zoneId,
            String zoneName,
            BigDecimal deliveryFee,
            BigDecimal returnFee,
            BigDecimal standardDeliveryFee,
            BigDecimal standardReturnFee
    ) {}
}
