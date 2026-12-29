package com.colisflow.service;

import com.colisflow.dto.AuthDtos.UserSummary;
import com.colisflow.dto.UserDtos.*;
import com.colisflow.entity.PickupAddress;
import com.colisflow.entity.User;
import com.colisflow.entity.enums.Role;
import com.colisflow.entity.enums.UserStatus;
import com.colisflow.exception.ApiException;
import com.colisflow.repository.PickupAddressRepository;
import com.colisflow.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository userRepository;
    private final PickupAddressRepository pickupAddressRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthService authService;
    private final AuditService auditService;

    public List<UserSummary> listUsers(Role role) {
        List<User> users = role != null
                ? userRepository.findByRoleOrderByCreatedAtDesc(role)
                : userRepository.findAllByOrderByCreatedAtDesc();
        return users.stream().map(authService::toSummary).toList();
    }

    public List<UserSummary> listActiveCouriers() {
        return userRepository.findByRoleAndStatusOrderByFullNameAsc(Role.LIVREUR, UserStatus.ACTIVE)
                .stream().map(authService::toSummary).toList();
    }

    public List<UserSummary> listClients() {
        return userRepository.findByRoleOrderByCreatedAtDesc(Role.CLIENT)
                .stream().map(authService::toSummary).toList();
    }

    @Transactional
    public UserSummary createUser(CreateUserRequest req, User actor) {
        if (userRepository.existsByEmailIgnoreCase(req.email().trim())) {
            throw ApiException.conflict("Un compte avec cet email existe déjà");
        }
        User user = User.builder()
                .email(req.email().trim().toLowerCase())
                .passwordHash(passwordEncoder.encode(req.password()))
                .fullName(req.fullName().trim())
                .phone(req.phone().trim())
                .role(req.role())
                .status(req.status() != null ? req.status() : UserStatus.ACTIVE)
                .companyName(req.companyName())
                .taxId(req.taxId())
                .rib(req.rib())
                .bankName(req.bankName())
                .assignedZone(req.assignedZone())
                .vehicleInfo(req.vehicleInfo())
                .vip(req.vip())
                .build();
        user = userRepository.save(user);
        auditService.log(actor, "USER_CREATED", "USER", String.valueOf(user.getId()),
                "Compte créé: " + user.getEmail() + " (" + user.getRole() + ")");
        return authService.toSummary(user);
    }

    @Transactional
    public UserSummary updateUser(Long id, UpdateUserRequest req, User actor) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Utilisateur introuvable"));
        user.setFullName(req.fullName().trim());
        user.setPhone(req.phone().trim());
        if (req.role() != null) user.setRole(req.role());
        if (req.status() != null) user.setStatus(req.status());
        user.setCompanyName(req.companyName());
        user.setTaxId(req.taxId());
        user.setRib(req.rib());
        user.setBankName(req.bankName());
        user.setAssignedZone(req.assignedZone());
        user.setVehicleInfo(req.vehicleInfo());
        if (req.vip() != null) user.setVip(req.vip());
        user.setAvatarInitials(User.computeInitials(user.getFullName()));
        user = userRepository.save(user);

        auditService.log(actor, "USER_UPDATED", "USER", String.valueOf(user.getId()),
                "Compte modifié: " + user.getEmail() + " [" + user.getStatus() + "]");
        return authService.toSummary(user);
    }

    @Transactional
    public UserSummary updateStatus(Long id, UserStatus status, User actor) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Utilisateur introuvable"));
        user.setStatus(status);
        user = userRepository.save(user);
        auditService.log(actor, "USER_STATUS_CHANGED", "USER", String.valueOf(user.getId()),
                "Statut de " + user.getEmail() + " -> " + status);
        return authService.toSummary(user);
    }

    // --- Pickup addresses ---
    public List<PickupAddressResponse> listAddresses(Long clientId) {
        return pickupAddressRepository.findByClientIdOrderByDefaultAddressDescCreatedAtDesc(clientId)
                .stream().map(this::toAddressResponse).toList();
    }

    @Transactional
    public PickupAddressResponse addAddress(User client, PickupAddressRequest req) {
        if (req.defaultAddress()) {
            pickupAddressRepository.findByClientIdOrderByDefaultAddressDescCreatedAtDesc(client.getId())
                    .forEach(a -> {
                        if (a.isDefaultAddress()) {
                            a.setDefaultAddress(false);
                            pickupAddressRepository.save(a);
                        }
                    });
        }
        boolean makeDefault = req.defaultAddress() ||
                pickupAddressRepository.findByClientIdOrderByDefaultAddressDescCreatedAtDesc(client.getId()).isEmpty();

        PickupAddress addr = PickupAddress.builder()
                .client(client)
                .label(req.label().trim())
                .address(req.address().trim())
                .cityGovernorate(req.cityGovernorate().trim())
                .postalCode(req.postalCode())
                .contactName(req.contactName() != null && !req.contactName().isBlank() ? req.contactName() : client.getFullName())
                .contactPhone(req.contactPhone() != null && !req.contactPhone().isBlank() ? req.contactPhone() : client.getPhone())
                .defaultAddress(makeDefault)
                .build();
        return toAddressResponse(pickupAddressRepository.save(addr));
    }

    @Transactional
    public void deleteAddress(User client, Long addressId) {
        PickupAddress addr = pickupAddressRepository.findByIdAndClientId(addressId, client.getId())
                .orElseThrow(() -> ApiException.notFound("Adresse de ramassage introuvable"));
        pickupAddressRepository.delete(addr);
    }

    private PickupAddressResponse toAddressResponse(PickupAddress a) {
        return new PickupAddressResponse(
                a.getId(), a.getClient().getId(), a.getLabel(), a.getAddress(),
                a.getCityGovernorate(), a.getPostalCode(), a.getContactName(),
                a.getContactPhone(), a.isDefaultAddress()
        );
    }
}
