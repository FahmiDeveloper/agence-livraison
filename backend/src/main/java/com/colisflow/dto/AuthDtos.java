package com.colisflow.dto;

import com.colisflow.entity.enums.Role;
import com.colisflow.entity.enums.UserStatus;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public final class AuthDtos {
    private AuthDtos() {}

    public record LoginRequest(
            @NotBlank @Email String email,
            @NotBlank String password
    ) {}

    public record RegisterRequest(
            @NotBlank @Email String email,
            @NotBlank @Size(min = 6, max = 100) String password,
            @NotBlank String fullName,
            @NotBlank String phone,
            String companyName,
            String taxId,
            String rib,
            String bankName,
            String pickupAddress,
            String cityGovernorate
    ) {}

    public record AuthResponse(
            String token,
            UserSummary user
    ) {}

    public record UserSummary(
            Long id,
            String email,
            String fullName,
            String phone,
            Role role,
            UserStatus status,
            String companyName,
            String taxId,
            String rib,
            String bankName,
            String assignedZone,
            String vehicleInfo,
            boolean vip,
            String avatarInitials,
            Instant createdAt
    ) {}

    public record UpdateProfileRequest(
            @NotBlank String fullName,
            @NotBlank String phone,
            String companyName,
            String taxId,
            String rib,
            String bankName,
            String vehicleInfo
    ) {}

    public record ChangePasswordRequest(
            @NotBlank String currentPassword,
            @NotBlank @Size(min = 6, max = 100) String newPassword
    ) {}
}
