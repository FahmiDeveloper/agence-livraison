package com.colisflow.service;

import com.colisflow.dto.OperationsDtos.*;
import com.colisflow.entity.CashReconciliation;
import com.colisflow.entity.Parcel;
import com.colisflow.entity.User;
import com.colisflow.entity.enums.ParcelStatus;
import com.colisflow.entity.enums.ReconciliationStatus;
import com.colisflow.entity.enums.Role;
import com.colisflow.entity.enums.UserStatus;
import com.colisflow.exception.ApiException;
import com.colisflow.repository.CashReconciliationRepository;
import com.colisflow.repository.ParcelRepository;
import com.colisflow.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Year;
import java.time.ZoneOffset;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReconciliationService {

    private final CashReconciliationRepository reconciliationRepository;
    private final ParcelRepository parcelRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;

    public List<CourierCashSummary> getCourierCashSummaries() {
        List<User> couriers = userRepository.findByRoleAndStatusOrderByFullNameAsc(Role.LIVREUR, UserStatus.ACTIVE);
        return couriers.stream().map(this::buildSummary).toList();
    }

    public CourierCashSummary getCourierWallet(User courier) {
        return buildSummary(courier);
    }

    private CourierCashSummary buildSummary(User courier) {
        List<Parcel> unReconciled = parcelRepository.findByCourierIdAndStatusInAndReconciliationIsNull(
                courier.getId(), List.of(ParcelStatus.LIVRE, ParcelStatus.PAYE));
        BigDecimal expected = unReconciled.stream()
                .map(Parcel::getCodAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        List<Parcel> active = parcelRepository.findByCourierIdAndStatusInOrderByUpdatedAtDesc(
                courier.getId(), List.of(ParcelStatus.EN_COURS_LIVRAISON, ParcelStatus.REPORTE, ParcelStatus.INJOIGNABLE));

        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        List<Parcel> allDelivered = parcelRepository.findByCourierIdAndStatusInOrderByUpdatedAtDesc(
                courier.getId(), List.of(ParcelStatus.LIVRE, ParcelStatus.PAYE));
        List<Parcel> deliveredToday = allDelivered.stream()
                .filter(p -> p.getDeliveredAt() != null &&
                        p.getDeliveredAt().atZone(ZoneOffset.UTC).toLocalDate().equals(today))
                .toList();
        BigDecimal todayCollected = deliveredToday.stream()
                .map(Parcel::getCodAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new CourierCashSummary(
                courier.getId(), courier.getFullName(), courier.getPhone(), courier.getAssignedZone(),
                unReconciled.size(), expected, active.size(), deliveredToday.size(), todayCollected
        );
    }

    public List<ReconciliationResponse> listReconciliations(User currentUser) {
        List<CashReconciliation> list = currentUser.getRole() == Role.LIVREUR
                ? reconciliationRepository.findByCourierIdOrderByCreatedAtDesc(currentUser.getId())
                : reconciliationRepository.findAllByOrderByCreatedAtDesc();
        return list.stream().map(this::toResponse).toList();
    }

    @Transactional
    public ReconciliationResponse createReconciliation(CreateReconciliationRequest req, User agent) {
        User courier = userRepository.findById(req.courierId())
                .orElseThrow(() -> ApiException.notFound("Livreur introuvable"));

        List<Parcel> parcels = parcelRepository.findByCourierIdAndStatusInAndReconciliationIsNull(
                courier.getId(), List.of(ParcelStatus.LIVRE, ParcelStatus.PAYE));

        if (parcels.isEmpty()) {
            throw ApiException.badRequest("Aucun colis livré en attente de rapprochement pour ce livreur");
        }

        BigDecimal expected = parcels.stream()
                .map(Parcel::getCodAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal remitted = req.remittedAmount();
        BigDecimal discrepancy = remitted.subtract(expected);
        ReconciliationStatus status = discrepancy.compareTo(BigDecimal.ZERO) == 0
                ? ReconciliationStatus.BALANCED
                : ReconciliationStatus.DISCREPANCY;

        String ref = "RAP-" + Year.now().getValue() + "-" + String.format("%04d", reconciliationRepository.count() + 1);

        CashReconciliation rec = CashReconciliation.builder()
                .reference(ref)
                .courier(courier)
                .agent(agent)
                .reconciliationDate(LocalDate.now())
                .parcelCount(parcels.size())
                .expectedAmount(expected)
                .remittedAmount(remitted)
                .discrepancyAmount(discrepancy)
                .status(status)
                .notes(req.notes())
                .build();

        rec = reconciliationRepository.save(rec);

        for (Parcel p : parcels) {
            p.setReconciliation(rec);
            parcelRepository.save(p);
        }

        auditService.log(agent, "CASH_RECONCILED", "RECONCILIATION", rec.getReference(),
                "Caisse " + courier.getFullName() + ": attendu=" + expected + " DT, versé=" + remitted + " DT, écart=" + discrepancy + " DT");

        return toResponse(rec);
    }

    private ReconciliationResponse toResponse(CashReconciliation r) {
        return new ReconciliationResponse(
                r.getId(), r.getReference(),
                r.getCourier().getId(), r.getCourier().getFullName(),
                r.getAgent().getId(), r.getAgent().getFullName(),
                r.getReconciliationDate(), r.getParcelCount(),
                r.getExpectedAmount(), r.getRemittedAmount(), r.getDiscrepancyAmount(),
                r.getStatus(), r.getNotes(), r.getCreatedAt()
        );
    }
}
