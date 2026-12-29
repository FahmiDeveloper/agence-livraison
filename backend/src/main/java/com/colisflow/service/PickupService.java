package com.colisflow.service;

import com.colisflow.dto.OperationsDtos.*;
import com.colisflow.entity.PickupAddress;
import com.colisflow.entity.PickupRequest;
import com.colisflow.entity.User;
import com.colisflow.entity.enums.ParcelStatus;
import com.colisflow.entity.enums.PickupStatus;
import com.colisflow.entity.enums.Role;
import com.colisflow.exception.ApiException;
import com.colisflow.repository.ParcelRepository;
import com.colisflow.repository.PickupAddressRepository;
import com.colisflow.repository.PickupRequestRepository;
import com.colisflow.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.Year;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PickupService {

    private final PickupRequestRepository pickupRepository;
    private final PickupAddressRepository addressRepository;
    private final UserRepository userRepository;
    private final ParcelRepository parcelRepository;
    private final AuditService auditService;

    private final AtomicInteger counter = new AtomicInteger(100);

    public List<PickupResponse> listPickups(User currentUser) {
        List<PickupRequest> list = switch (currentUser.getRole()) {
            case CLIENT -> pickupRepository.findByClientIdOrderByCreatedAtDesc(currentUser.getId());
            case LIVREUR -> pickupRepository.findByAssignedCourierIdOrderByRequestedDateAscCreatedAtDesc(currentUser.getId());
            default -> pickupRepository.findAllByOrderByCreatedAtDesc();
        };
        return list.stream().map(this::toResponse).toList();
    }

    @Transactional
    public PickupResponse createPickup(CreatePickupRequest req, User client) {
        if (client.getRole() != Role.CLIENT && client.getRole() != Role.ADMIN) {
            throw ApiException.forbidden("Seul un client expéditeur peut demander un ramassage");
        }
        PickupAddress address = null;
        if (req.pickupAddressId() != null) {
            address = addressRepository.findByIdAndClientId(req.pickupAddressId(), client.getId())
                    .orElseThrow(() -> ApiException.notFound("Adresse de ramassage introuvable"));
        } else {
            address = addressRepository.findFirstByClientIdAndDefaultAddressTrue(client.getId()).orElse(null);
        }

        int count = req.parcelCount() != null && req.parcelCount() > 0
                ? req.parcelCount()
                : (int) parcelRepository.countByClientIdAndStatus(client.getId(), ParcelStatus.EN_ATTENTE);

        String code = "PU-" + Year.now().getValue() + "-" + (counter.incrementAndGet() + (int) pickupRepository.count());

        PickupRequest pr = PickupRequest.builder()
                .code(code)
                .client(client)
                .pickupAddress(address)
                .requestedDate(req.requestedDate() != null ? req.requestedDate() : LocalDate.now())
                .parcelCount(Math.max(count, 1))
                .notes(req.notes())
                .status(PickupStatus.PENDING)
                .build();

        pr = pickupRepository.save(pr);
        auditService.log(client, "PICKUP_REQUESTED", "PICKUP", pr.getCode(),
                "Demande de ramassage créée (" + pr.getParcelCount() + " colis)");
        return toResponse(pr);
    }

    @Transactional
    public PickupResponse assignCourier(Long id, AssignPickupRequest req, User actor) {
        PickupRequest pr = pickupRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Demande de ramassage introuvable"));
        User courier = userRepository.findById(req.courierId())
                .orElseThrow(() -> ApiException.notFound("Livreur introuvable"));
        pr.setAssignedCourier(courier);
        pr.setStatus(PickupStatus.ASSIGNED);
        pr = pickupRepository.save(pr);
        auditService.log(actor, "PICKUP_ASSIGNED", "PICKUP", pr.getCode(),
                "Assigné à " + courier.getFullName());
        return toResponse(pr);
    }

    @Transactional
    public PickupResponse markCollected(Long id, User actor) {
        PickupRequest pr = pickupRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Demande de ramassage introuvable"));
        pr.setStatus(PickupStatus.COLLECTED);
        pr.setCollectedAt(Instant.now());
        pr = pickupRepository.save(pr);
        auditService.log(actor, "PICKUP_COLLECTED", "PICKUP", pr.getCode(), "Ramassage effectué");
        return toResponse(pr);
    }

    @Transactional
    public PickupResponse cancelPickup(Long id, User actor) {
        PickupRequest pr = pickupRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Demande de ramassage introuvable"));
        if (actor.getRole() == Role.CLIENT && !pr.getClient().getId().equals(actor.getId())) {
            throw ApiException.forbidden("Accès refusé");
        }
        pr.setStatus(PickupStatus.CANCELLED);
        pr = pickupRepository.save(pr);
        auditService.log(actor, "PICKUP_CANCELLED", "PICKUP", pr.getCode(), "Demande annulée");
        return toResponse(pr);
    }

    private PickupResponse toResponse(PickupRequest p) {
        return new PickupResponse(
                p.getId(), p.getCode(),
                p.getClient().getId(), p.getClient().getFullName(), p.getClient().getCompanyName(), p.getClient().getPhone(),
                p.getPickupAddress() != null ? p.getPickupAddress().getId() : null,
                p.getPickupAddress() != null ? p.getPickupAddress().getLabel() : "Non spécifiée",
                p.getPickupAddress() != null ? p.getPickupAddress().getAddress() : "-",
                p.getPickupAddress() != null ? p.getPickupAddress().getCityGovernorate() : "-",
                p.getAssignedCourier() != null ? p.getAssignedCourier().getId() : null,
                p.getAssignedCourier() != null ? p.getAssignedCourier().getFullName() : null,
                p.getRequestedDate(), p.getParcelCount(), p.getNotes(),
                p.getStatus(), p.getCollectedAt(), p.getCreatedAt()
        );
    }
}
