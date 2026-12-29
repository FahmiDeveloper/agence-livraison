package com.colisflow.service;

import com.colisflow.dto.AuthDtos.*;
import com.colisflow.entity.PickupAddress;
import com.colisflow.entity.User;
import com.colisflow.entity.enums.Role;
import com.colisflow.entity.enums.UserStatus;
import com.colisflow.exception.ApiException;
import com.colisflow.repository.PickupAddressRepository;
import com.colisflow.repository.UserRepository;
import com.colisflow.security.CustomUserDetails;
import com.colisflow.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuthService {

    private final UserRepository userRepository;
    private final PickupAddressRepository pickupAddressRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final AuditService auditService;

    @Transactional
    public AuthResponse login(LoginRequest req) {
        User user = userRepository.findByEmailIgnoreCase(req.email().trim())
                .orElseThrow(() -> ApiException.unauthorized("Email ou mot de passe incorrect"));

        if (user.getStatus() == UserStatus.PENDING) {
            throw ApiException.forbidden("Votre compte est en attente de validation par l'agence");
        }
        if (user.getStatus() == UserStatus.REJECTED) {
            throw ApiException.forbidden("Votre inscription a été refusée. Veuillez contacter l'agence");
        }
        if (user.getStatus() == UserStatus.SUSPENDED) {
            throw ApiException.forbidden("Votre compte est temporairement suspendu");
        }

        Authentication auth = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(req.email().trim(), req.password()));
        CustomUserDetails principal = (CustomUserDetails) auth.getPrincipal();
        String token = jwtService.generateToken(principal);

        auditService.log(user, "LOGIN", "USER", String.valueOf(user.getId()), "Connexion réussie");
        return new AuthResponse(token, toSummary(user));
    }

    @Transactional
    public UserSummary registerClient(RegisterRequest req) {
        if (userRepository.existsByEmailIgnoreCase(req.email().trim())) {
            throw ApiException.conflict("Un compte avec cet email existe déjà");
        }

        User user = User.builder()
                .email(req.email().trim().toLowerCase())
                .passwordHash(passwordEncoder.encode(req.password()))
                .fullName(req.fullName().trim())
                .phone(req.phone().trim())
                .role(Role.CLIENT)
                .status(UserStatus.PENDING) // agency validates per specification C1
                .companyName(req.companyName())
                .taxId(req.taxId())
                .rib(req.rib())
                .bankName(req.bankName())
                .build();
        user = userRepository.save(user);

        if (req.pickupAddress() != null && !req.pickupAddress().isBlank()) {
            PickupAddress addr = PickupAddress.builder()
                    .client(user)
                    .label("Adresse principale")
                    .address(req.pickupAddress().trim())
                    .cityGovernorate(req.cityGovernorate() != null && !req.cityGovernorate().isBlank()
                            ? req.cityGovernorate().trim() : "Tunis")
                    .contactName(user.getFullName())
                    .contactPhone(user.getPhone())
                    .defaultAddress(true)
                    .build();
            pickupAddressRepository.save(addr);
        }

        auditService.log(user, "CLIENT_REGISTERED", "USER", String.valueOf(user.getId()),
                "Nouveau client inscrit (en attente de validation): " + user.getEmail());
        return toSummary(user);
    }

    public User getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof CustomUserDetails principal)) {
            throw ApiException.unauthorized("Authentification requise");
        }
        return userRepository.findById(principal.getId())
                .orElseThrow(() -> ApiException.unauthorized("Utilisateur introuvable"));
    }

    @Transactional
    public UserSummary updateProfile(UpdateProfileRequest req) {
        User user = getCurrentUser();
        user.setFullName(req.fullName().trim());
        user.setPhone(req.phone().trim());
        user.setCompanyName(req.companyName());
        user.setTaxId(req.taxId());
        user.setRib(req.rib());
        user.setBankName(req.bankName());
        user.setVehicleInfo(req.vehicleInfo());
        user.setAvatarInitials(User.computeInitials(user.getFullName()));
        user = userRepository.save(user);
        auditService.log(user, "PROFILE_UPDATED", "USER", String.valueOf(user.getId()), "Profil mis à jour");
        return toSummary(user);
    }

    @Transactional
    public void changePassword(ChangePasswordRequest req) {
        User user = getCurrentUser();
        if (!passwordEncoder.matches(req.currentPassword(), user.getPasswordHash())) {
            throw ApiException.badRequest("Mot de passe actuel incorrect");
        }
        user.setPasswordHash(passwordEncoder.encode(req.newPassword()));
        userRepository.save(user);
        auditService.log(user, "PASSWORD_CHANGED", "USER", String.valueOf(user.getId()), "Mot de passe modifié");
    }

    public UserSummary toSummary(User u) {
        return new UserSummary(
                u.getId(), u.getEmail(), u.getFullName(), u.getPhone(),
                u.getRole(), u.getStatus(), u.getCompanyName(), u.getTaxId(),
                u.getRib(), u.getBankName(), u.getAssignedZone(), u.getVehicleInfo(),
                u.isVip(), u.getAvatarInitials(), u.getCreatedAt()
        );
    }
}
