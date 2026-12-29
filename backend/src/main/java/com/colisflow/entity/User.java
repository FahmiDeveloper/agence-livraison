package com.colisflow.entity;

import com.colisflow.entity.enums.Role;
import com.colisflow.entity.enums.UserStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "users")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 150)
    private String email;

    @Column(name = "password_hash", nullable = false, length = 255)
    private String passwordHash;

    @Column(name = "full_name", nullable = false, length = 150)
    private String fullName;

    @Column(nullable = false, length = 30)
    private String phone;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private UserStatus status = UserStatus.ACTIVE;

    @Column(name = "company_name", length = 150)
    private String companyName;

    @Column(name = "tax_id", length = 80)
    private String taxId;

    @Column(length = 50)
    private String rib;

    @Column(name = "bank_name", length = 100)
    private String bankName;

    @Column(name = "assigned_zone", length = 100)
    private String assignedZone;

    @Column(name = "vehicle_info", length = 100)
    private String vehicleInfo;

    @Column(name = "is_vip", nullable = false)
    @Builder.Default
    private boolean vip = false;

    @Column(name = "avatar_initials", length = 4)
    private String avatarInitials;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
        if (this.avatarInitials == null || this.avatarInitials.isBlank()) {
            this.avatarInitials = computeInitials(this.fullName);
        }
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = Instant.now();
        if (this.avatarInitials == null || this.avatarInitials.isBlank()) {
            this.avatarInitials = computeInitials(this.fullName);
        }
    }

    public static String computeInitials(String name) {
        if (name == null || name.isBlank()) return "CF";
        String[] parts = name.trim().split("\\s+");
        if (parts.length == 1) return parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase();
        return ("" + parts[0].charAt(0) + parts[parts.length - 1].charAt(0)).toUpperCase();
    }
}
