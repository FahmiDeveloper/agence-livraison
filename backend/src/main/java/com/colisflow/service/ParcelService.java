package com.colisflow.service;

import com.colisflow.dto.ParcelDtos.*;
import com.colisflow.entity.*;
import com.colisflow.entity.enums.ParcelStatus;
import com.colisflow.entity.enums.Role;
import com.colisflow.exception.ApiException;
import com.colisflow.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.LocalDate;
import java.time.Year;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ParcelService {

    private final ParcelRepository parcelRepository;
    private final ParcelStatusHistoryRepository historyRepository;
    private final ZoneRepository zoneRepository;
    private final UserRepository userRepository;
    private final PickupAddressRepository pickupAddressRepository;
    private final PricingService pricingService;
    private final AuditService auditService;

    private final SecureRandom random = new SecureRandom();

    public List<ParcelResponse> searchParcels(User currentUser, ParcelStatus status, Long zoneId,
                                              Long courierId, Long clientId, String query) {
        Specification<Parcel> spec = Specification.where(null);

        // Strict RBAC scoping
        if (currentUser.getRole() == Role.CLIENT) {
            spec = spec.and((r, q, cb) -> cb.equal(r.get("client").get("id"), currentUser.getId()));
        } else if (currentUser.getRole() == Role.LIVREUR) {
            spec = spec.and((r, q, cb) -> cb.equal(r.get("courier").get("id"), currentUser.getId()));
        } else if (clientId != null) {
            spec = spec.and((r, q, cb) -> cb.equal(r.get("client").get("id"), clientId));
        }

        if (status != null) {
            spec = spec.and((r, q, cb) -> cb.equal(r.get("status"), status));
        }
        if (zoneId != null) {
            spec = spec.and((r, q, cb) -> cb.equal(r.get("zone").get("id"), zoneId));
        }
        if (courierId != null && currentUser.getRole() != Role.LIVREUR) {
            spec = spec.and((r, q, cb) -> cb.equal(r.get("courier").get("id"), courierId));
        }
        if (query != null && !query.isBlank()) {
            String like = "%" + query.trim().toLowerCase(Locale.ROOT) + "%";
            spec = spec.and((r, q, cb) -> cb.or(
                    cb.like(cb.lower(r.get("trackingCode")), like),
                    cb.like(cb.lower(r.get("recipientName")), like),
                    cb.like(cb.lower(r.get("recipientPhone")), like),
                    cb.like(cb.lower(r.get("cityGovernorate")), like),
                    cb.like(cb.lower(r.get("deliveryAddress")), like)
            ));
        }

        return parcelRepository.findAll(spec, Sort.by(Sort.Direction.DESC, "createdAt"))
                .stream().map(p -> toResponse(p, false)).toList();
    }

    public ParcelResponse getParcelById(Long id, User currentUser) {
        Parcel p = parcelRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Colis introuvable"));
        enforceReadAccess(p, currentUser);
        return toResponse(p, true);
    }

    public ParcelResponse getParcelByCode(String code, User currentUser) {
        Parcel p = parcelRepository.findByTrackingCodeIgnoreCase(code.trim())
                .orElseThrow(() -> ApiException.notFound("Colis introuvable: " + code));
        enforceReadAccess(p, currentUser);
        return toResponse(p, true);
    }

    public PublicTrackingResponse getPublicTracking(String code) {
        Parcel p = parcelRepository.findByTrackingCodeIgnoreCase(code.trim())
                .orElseThrow(() -> ApiException.notFound("Aucun colis trouvé avec le numéro de suivi " + code));

        List<PublicTrackingEvent> events = historyRepository.findByParcelIdOrderByCreatedAtAsc(p.getId())
                .stream()
                .map(h -> new PublicTrackingEvent(
                        h.getNewStatus(),
                        h.getNewStatus().getLabel(),
                        h.getNote(),
                        h.getLocation(),
                        h.getRescheduledDate(),
                        h.getCreatedAt()
                )).toList();

        String sender = p.getClient().getCompanyName() != null && !p.getClient().getCompanyName().isBlank()
                ? p.getClient().getCompanyName()
                : p.getClient().getFullName();

        return new PublicTrackingResponse(
                p.getTrackingCode(),
                p.getStatus(),
                p.getStatus().getLabel(),
                p.getCityGovernorate(),
                sender,
                p.getCodAmount(),
                p.isFragile(),
                p.isOpenable(),
                p.getRescheduledDate(),
                p.getCreatedAt(),
                p.getUpdatedAt(),
                p.getDeliveredAt(),
                events
        );
    }

    @Transactional
    public ParcelResponse createParcel(CreateParcelRequest req, User actor, String batchCode) {
        User client = actor;
        if ((actor.getRole() == Role.ADMIN || actor.getRole() == Role.AGENT) && req.clientId() != null) {
            client = userRepository.findById(req.clientId())
                    .orElseThrow(() -> ApiException.notFound("Client expéditeur introuvable"));
        } else if (actor.getRole() == Role.LIVREUR) {
            throw ApiException.forbidden("Un livreur ne peut pas créer de colis");
        }

        Zone zone = zoneRepository.findById(req.zoneId())
                .orElseThrow(() -> ApiException.notFound("Ville / gouvernorat introuvable"));

        PickupAddress pickupAddress = null;
        if (req.pickupAddressId() != null) {
            pickupAddress = pickupAddressRepository.findByIdAndClientId(req.pickupAddressId(), client.getId()).orElse(null);
        }
        if (pickupAddress == null) {
            pickupAddress = pickupAddressRepository.findFirstByClientIdAndDefaultAddressTrue(client.getId()).orElse(null);
        }

        PricingService.EffectiveFees fees = pricingService.resolveFees(client.getId(), zone);
        BigDecimal cod = req.codAmount() != null ? req.codAmount() : BigDecimal.ZERO;
        BigDecimal net = cod.subtract(fees.deliveryFee());

        Parcel parcel = Parcel.builder()
                .trackingCode(generateTrackingCode())
                .client(client)
                .pickupAddress(pickupAddress)
                .zone(zone)
                .cityGovernorate(zone.getName())
                .recipientName(req.recipientName().trim())
                .recipientPhone(req.recipientPhone().trim())
                .recipientAltPhone(req.recipientAltPhone())
                .deliveryAddress(req.deliveryAddress().trim())
                .codAmount(cod)
                .deliveryFee(fees.deliveryFee())
                .returnFee(fees.returnFee())
                .netAmount(net)
                .weightKg(req.weightKg() != null ? req.weightKg() : new BigDecimal("1.00"))
                .description(req.description())
                .fragile(req.fragile())
                .openable(req.openable())
                .notes(req.notes())
                .status(ParcelStatus.EN_ATTENTE)
                .batchCode(batchCode)
                .build();

        parcel = parcelRepository.save(parcel);

        recordHistory(parcel, null, ParcelStatus.EN_ATTENTE, actor,
                "Colis créé et prêt pour le ramassage", null, null,
                pickupAddress != null ? pickupAddress.getCityGovernorate() : zone.getName());

        auditService.log(actor, "PARCEL_CREATED", "PARCEL", parcel.getTrackingCode(),
                "Colis créé pour " + parcel.getRecipientName() + " (" + parcel.getCityGovernorate() + ") COD " + cod + " DT");

        return toResponse(parcel, true);
    }

    @Transactional
    public ParcelResponse updateParcel(Long id, UpdateParcelRequest req, User actor) {
        Parcel p = parcelRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Colis introuvable"));

        if (actor.getRole() == Role.CLIENT) {
            if (!p.getClient().getId().equals(actor.getId())) {
                throw ApiException.forbidden("Accès refusé");
            }
            if (p.getStatus() != ParcelStatus.EN_ATTENTE) {
                throw ApiException.badRequest("Impossible de modifier un colis déjà pris en charge");
            }
        }

        p.setRecipientName(req.recipientName().trim());
        p.setRecipientPhone(req.recipientPhone().trim());
        p.setRecipientAltPhone(req.recipientAltPhone());
        p.setDeliveryAddress(req.deliveryAddress().trim());
        if (req.zoneId() != null) {
            Zone z = zoneRepository.findById(req.zoneId())
                    .orElseThrow(() -> ApiException.notFound("Zone introuvable"));
            p.setZone(z);
            p.setCityGovernorate(z.getName());
            PricingService.EffectiveFees fees = pricingService.resolveFees(p.getClient().getId(), z);
            p.setDeliveryFee(fees.deliveryFee());
            p.setReturnFee(fees.returnFee());
        }
        if (req.codAmount() != null) p.setCodAmount(req.codAmount());
        if (req.weightKg() != null) p.setWeightKg(req.weightKg());
        p.setDescription(req.description());
        if (req.fragile() != null) p.setFragile(req.fragile());
        if (req.openable() != null) p.setOpenable(req.openable());
        p.setNotes(req.notes());
        p.setNetAmount(p.getCodAmount().subtract(p.getDeliveryFee()));

        p = parcelRepository.save(p);
        auditService.log(actor, "PARCEL_UPDATED", "PARCEL", p.getTrackingCode(), "Informations colis modifiées");
        return toResponse(p, true);
    }

    @Transactional
    public ParcelResponse updateStatus(Long id, UpdateStatusRequest req, User actor) {
        Parcel p = parcelRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Colis introuvable"));

        if (actor.getRole() == Role.CLIENT) {
            throw ApiException.forbidden("Un client ne peut pas modifier le statut logistique d'un colis");
        }
        if (actor.getRole() == Role.LIVREUR) {
            if (p.getCourier() == null || !p.getCourier().getId().equals(actor.getId())) {
                if (req.status() != ParcelStatus.RAMASSE) {
                    throw ApiException.forbidden("Ce colis ne vous est pas assigné");
                }
            }
        }

        // Business rules from PDF L4:
        if (req.status() == ParcelStatus.REPORTE && req.rescheduledDate() == null) {
            throw ApiException.badRequest("Une nouvelle date est obligatoire pour reporter la livraison");
        }
        if (req.status() == ParcelStatus.RETOUR_EN_COURS && (req.reason() == null || req.reason().isBlank())) {
            throw ApiException.badRequest("Un motif obligatoire doit être saisi pour une annulation ou un refus");
        }
        if (req.status() == ParcelStatus.PAYE && actor.getRole() != Role.ADMIN) {
            throw ApiException.forbidden("Seul un administrateur peut clôturer un colis en Payé");
        }

        ParcelStatus prev = p.getStatus();
        Instant now = Instant.now();
        p.setStatus(req.status());

        switch (req.status()) {
            case RAMASSE -> {
                p.setPickedUpAt(now);
                if (actor.getRole() == Role.LIVREUR) p.setCourier(actor);
            }
            case AU_DEPOT -> p.setReceivedAtHubAt(now);
            case EN_COURS_LIVRAISON -> p.setAssignedAt(now);
            case REPORTE -> {
                p.setRescheduledDate(req.rescheduledDate());
                p.setAttemptCount(p.getAttemptCount() + 1);
            }
            case INJOIGNABLE -> p.setAttemptCount(p.getAttemptCount() + 1);
            case LIVRE -> {
                p.setDeliveredAt(now);
                p.setRescheduledDate(null);
                p.setFailureReason(null);
                p.setNetAmount(p.getCodAmount().subtract(p.getDeliveryFee()));
            }
            case RETOUR_EN_COURS -> {
                p.setFailureReason(req.reason());
                p.setNetAmount(p.getReturnFee().negate());
            }
            case RETOURNE_EXPEDITEUR -> {
                p.setReturnedAt(now);
                p.setNetAmount(p.getReturnFee().negate());
            }
            case PAYE -> p.setPaidAt(now);
            default -> {}
        }

        p = parcelRepository.save(p);

        String location = req.location() != null && !req.location().isBlank()
                ? req.location()
                : (req.status() == ParcelStatus.AU_DEPOT ? "Hub Central ColisFlow" : p.getCityGovernorate());

        String defaultNote = switch (req.status()) {
            case RAMASSE -> "Colis collecté chez l'expéditeur";
            case AU_DEPOT -> "Colis réceptionné et trié au dépôt";
            case EN_COURS_LIVRAISON -> "Colis en cours de livraison par " + (p.getCourier() != null ? p.getCourier().getFullName() : actor.getFullName());
            case REPORTE -> "Livraison reportée au " + req.rescheduledDate();
            case INJOIGNABLE -> "Destinataire injoignable lors de la tentative";
            case LIVRE -> "Colis remis au destinataire — COD encaissé: " + p.getCodAmount() + " DT";
            case RETOUR_EN_COURS -> "Refus / Annulation : " + req.reason();
            case RETOURNE_EXPEDITEUR -> "Colis restitué physiquement à l'expéditeur";
            case PAYE -> "Montant net reversé et clôturé";
            default -> "Mise à jour du statut";
        };

        recordHistory(p, prev, req.status(), actor,
                req.note() != null && !req.note().isBlank() ? req.note() : defaultNote,
                req.reason(), req.rescheduledDate(), location);

        auditService.log(actor, "PARCEL_STATUS_CHANGED", "PARCEL", p.getTrackingCode(),
                prev.name() + " -> " + req.status().name() + (req.reason() != null ? " (" + req.reason() + ")" : ""));

        return toResponse(p, true);
    }

    @Transactional
    public List<ParcelResponse> assignToCourier(AssignCourierRequest req, User actor) {
        User courier = userRepository.findById(req.courierId())
                .orElseThrow(() -> ApiException.notFound("Livreur introuvable"));
        if (courier.getRole() != Role.LIVREUR) {
            throw ApiException.badRequest("L'utilisateur sélectionné n'est pas un livreur");
        }

        List<ParcelResponse> results = new ArrayList<>();
        Instant now = Instant.now();

        for (Long parcelId : req.parcelIds()) {
            Parcel p = parcelRepository.findById(parcelId)
                    .orElseThrow(() -> ApiException.notFound("Colis introuvable: " + parcelId));
            ParcelStatus prev = p.getStatus();
            p.setCourier(courier);
            p.setAssignedAt(now);
            if (p.getStatus() == ParcelStatus.AU_DEPOT || p.getStatus() == ParcelStatus.REPORTE || p.getStatus() == ParcelStatus.INJOIGNABLE) {
                p.setStatus(ParcelStatus.EN_COURS_LIVRAISON);
            }
            p = parcelRepository.save(p);

            String note = req.note() != null && !req.note().isBlank()
                    ? req.note()
                    : "Assigné au livreur " + courier.getFullName() + " (zone " + p.getCityGovernorate() + ")";

            recordHistory(p, prev, p.getStatus(), actor, note, null, null, "Hub Central - Dispatch");
            results.add(toResponse(p, false));
        }

        auditService.log(actor, "PARCELS_DISPATCHED", "COURIER", String.valueOf(courier.getId()),
                req.parcelIds().size() + " colis assignés à " + courier.getFullName());
        return results;
    }

    @Transactional
    public ScanResponse handleScan(ScanRequest req, User actor) {
        Parcel p = parcelRepository.findByTrackingCodeIgnoreCase(req.trackingCode().trim())
                .orElseThrow(() -> ApiException.notFound("Code inconnu : " + req.trackingCode()));

        String action = req.action() != null ? req.action().toUpperCase(Locale.ROOT) : "HUB_RECEIVE";

        return switch (action) {
            case "HUB_RECEIVE" -> {
                if (actor.getRole() != Role.ADMIN && actor.getRole() != Role.AGENT) {
                    throw ApiException.forbidden("Réception dépôt réservée aux agents et administrateurs");
                }
                ParcelResponse res = updateStatus(p.getId(), new UpdateStatusRequest(
                        ParcelStatus.AU_DEPOT,
                        req.note() != null ? req.note() : "Scan en rafale — réceptionné au Hub Central",
                        null, null, "Hub Central ColisFlow"
                ), actor);
                yield new ScanResponse(true, "Colis " + p.getTrackingCode() + " validé AU DÉPÔT (" + p.getCityGovernorate() + ")", res);
            }
            case "PICKUP" -> {
                ParcelResponse res = updateStatus(p.getId(), new UpdateStatusRequest(
                        ParcelStatus.RAMASSE,
                        req.note() != null ? req.note() : "Ramassage validé par scan code-barres/QR",
                        null, null, p.getPickupAddress() != null ? p.getPickupAddress().getCityGovernorate() : p.getCityGovernorate()
                ), actor);
                yield new ScanResponse(true, "Colis " + p.getTrackingCode() + " marqué RAMASSÉ", res);
            }
            case "OUT_FOR_DELIVERY" -> {
                if (actor.getRole() == Role.LIVREUR) {
                    p.setCourier(actor);
                    parcelRepository.save(p);
                }
                ParcelResponse res = updateStatus(p.getId(), new UpdateStatusRequest(
                        ParcelStatus.EN_COURS_LIVRAISON,
                        req.note() != null ? req.note() : "Sortie dépôt scannée pour tournée",
                        null, null, p.getCityGovernorate()
                ), actor);
                yield new ScanResponse(true, "Colis " + p.getTrackingCode() + " pris en charge EN COURS DE LIVRAISON", res);
            }
            case "RETURN_DEPOT" -> {
                ParcelResponse res = updateStatus(p.getId(), new UpdateStatusRequest(
                        ParcelStatus.RETOURNE_EXPEDITEUR,
                        req.note() != null ? req.note() : "Restitution retour scannée",
                        null, null, "Hub Central - Retours"
                ), actor);
                yield new ScanResponse(true, "Colis " + p.getTrackingCode() + " marqué RETOURNÉ À L'EXPÉDITEUR", res);
            }
            default -> {
                enforceReadAccess(p, actor);
                yield new ScanResponse(true, "Colis trouvé : " + p.getTrackingCode(), toResponse(p, true));
            }
        };
    }

    @Transactional
    public void deleteParcel(Long id, User actor) {
        Parcel p = parcelRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Colis introuvable"));
        if (actor.getRole() == Role.CLIENT) {
            if (!p.getClient().getId().equals(actor.getId()) || p.getStatus() != ParcelStatus.EN_ATTENTE) {
                throw ApiException.forbidden("Impossible de supprimer un colis déjà pris en charge");
            }
        } else if (actor.getRole() != Role.ADMIN) {
            throw ApiException.forbidden("Action non autorisée");
        }
        String code = p.getTrackingCode();
        parcelRepository.delete(p);
        auditService.log(actor, "PARCEL_DELETED", "PARCEL", code, "Colis supprimé");
    }

    public List<ParcelResponse> getBatchParcels(List<Long> ids, User actor) {
        List<Parcel> parcels = parcelRepository.findAllById(ids);
        return parcels.stream()
                .filter(p -> actor.getRole() == Role.ADMIN || actor.getRole() == Role.AGENT
                        || (actor.getRole() == Role.CLIENT && p.getClient().getId().equals(actor.getId()))
                        || (actor.getRole() == Role.LIVREUR && p.getCourier() != null && p.getCourier().getId().equals(actor.getId())))
                .map(p -> toResponse(p, false))
                .toList();
    }

    private void enforceReadAccess(Parcel p, User user) {
        if (user.getRole() == Role.ADMIN || user.getRole() == Role.AGENT) return;
        if (user.getRole() == Role.CLIENT && p.getClient().getId().equals(user.getId())) return;
        if (user.getRole() == Role.LIVREUR && p.getCourier() != null && p.getCourier().getId().equals(user.getId())) return;
        throw ApiException.forbidden("Vous n'avez pas accès à ce colis");
    }

    public void recordHistory(Parcel parcel, ParcelStatus prev, ParcelStatus next, User actor,
                              String note, String reason, LocalDate rescheduledDate, String location) {
        ParcelStatusHistory h = ParcelStatusHistory.builder()
                .parcel(parcel)
                .previousStatus(prev)
                .newStatus(next)
                .actor(actor)
                .actorName(actor.getFullName())
                .actorRole(actor.getRole().name())
                .note(note)
                .reason(reason)
                .rescheduledDate(rescheduledDate)
                .location(location)
                .build();
        historyRepository.save(h);
    }

    private String generateTrackingCode() {
        String year = String.valueOf(Year.now().getValue());
        for (int i = 0; i < 15; i++) {
            int num = 100000 + random.nextInt(900000);
            String code = "CF-" + year + "-" + num;
            if (!parcelRepository.existsByTrackingCodeIgnoreCase(code)) {
                return code;
            }
        }
        return "CF-" + year + "-" + System.currentTimeMillis() % 1000000;
    }

    public ParcelResponse toResponse(Parcel p, boolean includeHistory) {
        List<StatusHistoryResponse> hist = includeHistory
                ? historyRepository.findByParcelIdOrderByCreatedAtAsc(p.getId()).stream()
                    .map(h -> new StatusHistoryResponse(
                            h.getId(), h.getPreviousStatus(), h.getNewStatus(), h.getNewStatus().getLabel(),
                            h.getActorName(), h.getActorRole(), h.getNote(), h.getReason(),
                            h.getRescheduledDate(), h.getLocation(), h.getCreatedAt()))
                    .toList()
                : List.of();

        return new ParcelResponse(
                p.getId(), p.getTrackingCode(),
                p.getClient().getId(), p.getClient().getFullName(), p.getClient().getCompanyName(), p.getClient().getPhone(),
                p.getCourier() != null ? p.getCourier().getId() : null,
                p.getCourier() != null ? p.getCourier().getFullName() : null,
                p.getCourier() != null ? p.getCourier().getPhone() : null,
                p.getPickupAddress() != null ? p.getPickupAddress().getId() : null,
                p.getPickupAddress() != null ? p.getPickupAddress().getLabel() : null,
                p.getPickupAddress() != null ? p.getPickupAddress().getAddress() : null,
                p.getZone().getId(), p.getZone().getName(), p.getZone().getRegion(),
                p.getCityGovernorate(),
                p.getRecipientName(), p.getRecipientPhone(), p.getRecipientAltPhone(),
                p.getDeliveryAddress(),
                p.getCodAmount(), p.getDeliveryFee(), p.getReturnFee(), p.getNetAmount(),
                p.getWeightKg(), p.getDescription(), p.isFragile(), p.isOpenable(), p.getNotes(),
                p.getStatus(), p.getStatus().getLabel(), p.getRescheduledDate(), p.getFailureReason(),
                p.getAttemptCount(), p.getBatchCode(),
                p.getPickedUpAt(), p.getReceivedAtHubAt(), p.getAssignedAt(),
                p.getDeliveredAt(), p.getReturnedAt(), p.getPaidAt(),
                p.getInvoice() != null ? p.getInvoice().getId() : null,
                p.getReconciliation() != null ? p.getReconciliation().getId() : null,
                p.getCreatedAt(), p.getUpdatedAt(), hist
        );
    }
}
