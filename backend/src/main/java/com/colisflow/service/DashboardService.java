package com.colisflow.service;

import com.colisflow.dto.OperationsDtos.*;
import com.colisflow.entity.Parcel;
import com.colisflow.entity.User;
import com.colisflow.entity.enums.ParcelStatus;
import com.colisflow.entity.enums.PickupStatus;
import com.colisflow.entity.enums.Role;
import com.colisflow.entity.enums.UserStatus;
import com.colisflow.repository.ParcelRepository;
import com.colisflow.repository.PickupRequestRepository;
import com.colisflow.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DashboardService {

    private final ParcelRepository parcelRepository;
    private final UserRepository userRepository;
    private final PickupRequestRepository pickupRepository;
    private final InvoiceService invoiceService;

    public AdminDashboardStats getAdminStats() {
        List<Parcel> all = parcelRepository.findAll();

        Map<String, Long> breakdown = new LinkedHashMap<>();
        for (ParcelStatus s : ParcelStatus.values()) {
            breakdown.put(s.name(), 0L);
        }
        long pending = 0, pickedUp = 0, atHub = 0, inDel = 0, postponed = 0, unreach = 0,
                delivered = 0, retInProg = 0, returned = 0, paid = 0;

        BigDecimal totalRevenueFees = BigDecimal.ZERO;
        BigDecimal totalCodDelivered = BigDecimal.ZERO;
        BigDecimal cashInHands = BigDecimal.ZERO;
        double totalHours = 0;
        int timedCount = 0;

        for (Parcel p : all) {
            breakdown.merge(p.getStatus().name(), 1L, Long::sum);
            switch (p.getStatus()) {
                case EN_ATTENTE -> pending++;
                case RAMASSE -> pickedUp++;
                case AU_DEPOT -> atHub++;
                case EN_COURS_LIVRAISON -> inDel++;
                case REPORTE -> postponed++;
                case INJOIGNABLE -> unreach++;
                case LIVRE -> {
                    delivered++;
                    totalRevenueFees = totalRevenueFees.add(p.getDeliveryFee());
                    totalCodDelivered = totalCodDelivered.add(p.getCodAmount());
                    if (p.getReconciliation() == null) cashInHands = cashInHands.add(p.getCodAmount());
                }
                case PAYE -> {
                    paid++;
                    totalRevenueFees = totalRevenueFees.add(p.getDeliveryFee());
                    totalCodDelivered = totalCodDelivered.add(p.getCodAmount());
                }
                case RETOUR_EN_COURS -> retInProg++;
                case RETOURNE_EXPEDITEUR -> {
                    returned++;
                    totalRevenueFees = totalRevenueFees.add(p.getReturnFee());
                }
            }
            if (p.getDeliveredAt() != null && p.getCreatedAt() != null) {
                long mins = Duration.between(p.getCreatedAt(), p.getDeliveredAt()).toMinutes();
                if (mins > 0) {
                    totalHours += mins / 60.0;
                    timedCount++;
                }
            }
        }

        long totalClosed = delivered + paid + returned + retInProg;
        double successRate = totalClosed > 0
                ? BigDecimal.valueOf((delivered + paid) * 100.0 / totalClosed).setScale(1, RoundingMode.HALF_UP).doubleValue()
                : 0.0;
        double avgHours = timedCount > 0
                ? BigDecimal.valueOf(totalHours / timedCount).setScale(1, RoundingMode.HALF_UP).doubleValue()
                : 0.0;

        BigDecimal netPendingToClients = invoiceService.getClientBalances().stream()
                .map(ClientBalanceSummary::pendingNetPayable)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // Courier performance
        List<User> couriers = userRepository.findByRoleOrderByCreatedAtDesc(Role.LIVREUR);
        List<CourierPerformance> courierPerf = couriers.stream().map(c -> {
            List<Parcel> cp = all.stream().filter(p -> p.getCourier() != null && p.getCourier().getId().equals(c.getId())).toList();
            long cDel = cp.stream().filter(p -> p.getStatus() == ParcelStatus.LIVRE || p.getStatus() == ParcelStatus.PAYE).count();
            long cRet = cp.stream().filter(p -> p.getStatus() == ParcelStatus.RETOUR_EN_COURS || p.getStatus() == ParcelStatus.RETOURNE_EXPEDITEUR).count();
            double rate = (cDel + cRet) > 0 ? BigDecimal.valueOf(cDel * 100.0 / (cDel + cRet)).setScale(1, RoundingMode.HALF_UP).doubleValue() : 0.0;
            BigDecimal cash = cp.stream()
                    .filter(p -> p.getStatus() == ParcelStatus.LIVRE || p.getStatus() == ParcelStatus.PAYE)
                    .map(Parcel::getCodAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
            return new CourierPerformance(c.getId(), c.getFullName(), c.getAssignedZone(), cp.size(), cDel, cRet, rate, cash);
        }).sorted(Comparator.comparingLong(CourierPerformance::delivered).reversed()).toList();

        // Zone performance
        Map<String, List<Parcel>> byZone = all.stream().collect(Collectors.groupingBy(Parcel::getCityGovernorate));
        List<ZonePerformance> zonePerf = byZone.entrySet().stream().map(e -> {
            List<Parcel> zp = e.getValue();
            String region = zp.get(0).getZone().getRegion();
            long zDel = zp.stream().filter(p -> p.getStatus() == ParcelStatus.LIVRE || p.getStatus() == ParcelStatus.PAYE).count();
            long zRet = zp.stream().filter(p -> p.getStatus() == ParcelStatus.RETOUR_EN_COURS || p.getStatus() == ParcelStatus.RETOURNE_EXPEDITEUR).count();
            double rate = (zDel + zRet) > 0 ? BigDecimal.valueOf(zDel * 100.0 / (zDel + zRet)).setScale(1, RoundingMode.HALF_UP).doubleValue() : 0.0;
            BigDecimal rev = zp.stream()
                    .filter(p -> p.getStatus() == ParcelStatus.LIVRE || p.getStatus() == ParcelStatus.PAYE || p.getStatus() == ParcelStatus.RETOURNE_EXPEDITEUR)
                    .map(p -> p.getStatus() == ParcelStatus.RETOURNE_EXPEDITEUR ? p.getReturnFee() : p.getDeliveryFee())
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            return new ZonePerformance(e.getKey(), region, zp.size(), zDel, zRet, rate, rev);
        }).sorted(Comparator.comparingLong(ZonePerformance::totalParcels).reversed()).toList();

        return new AdminDashboardStats(
                all.size(), pending, pickedUp, atHub, inDel, postponed, unreach,
                delivered, retInProg, returned, paid,
                pickupRepository.countByStatus(PickupStatus.PENDING),
                userRepository.countByRoleAndStatus(Role.CLIENT, UserStatus.PENDING),
                userRepository.countByRoleAndStatus(Role.LIVREUR, UserStatus.ACTIVE),
                userRepository.countByRoleAndStatus(Role.CLIENT, UserStatus.ACTIVE),
                totalRevenueFees, totalCodDelivered, cashInHands, netPendingToClients,
                successRate, avgHours, breakdown, courierPerf, zonePerf, buildDailyTrend(all, 7)
        );
    }

    public ClientDashboardStats getClientStats(User client) {
        List<Parcel> mine = parcelRepository.findByClientIdOrderByCreatedAtDesc(client.getId());
        Map<String, Long> breakdown = new LinkedHashMap<>();
        for (ParcelStatus s : ParcelStatus.values()) breakdown.put(s.name(), 0L);

        long pending = 0, transit = 0, postponed = 0, delivered = 0, returned = 0, paid = 0;
        for (Parcel p : mine) {
            breakdown.merge(p.getStatus().name(), 1L, Long::sum);
            switch (p.getStatus()) {
                case EN_ATTENTE -> pending++;
                case RAMASSE, AU_DEPOT, EN_COURS_LIVRAISON, INJOIGNABLE -> transit++;
                case REPORTE -> postponed++;
                case LIVRE -> delivered++;
                case RETOUR_EN_COURS, RETOURNE_EXPEDITEUR -> returned++;
                case PAYE -> paid++;
            }
        }
        long closed = delivered + paid + returned;
        double rate = closed > 0
                ? BigDecimal.valueOf((delivered + paid) * 100.0 / closed).setScale(1, RoundingMode.HALF_UP).doubleValue()
                : 0.0;

        ClientBalanceSummary bal = invoiceService.getBalanceForClient(client.getId());
        BigDecimal totalFeesPending = bal.pendingDeliveryFees().add(bal.pendingReturnFees());

        return new ClientDashboardStats(
                mine.size(), pending, transit, postponed, delivered, returned, paid, rate,
                bal.pendingCodTotal(), totalFeesPending, bal.pendingNetPayable(), bal.totalAlreadyPaid(),
                breakdown, buildDailyTrend(mine, 7)
        );
    }

    private List<DailyMetric> buildDailyTrend(List<Parcel> parcels, int days) {
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM");
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        List<DailyMetric> trend = new ArrayList<>();
        for (int i = days - 1; i >= 0; i--) {
            LocalDate d = today.minusDays(i);
            long created = parcels.stream()
                    .filter(p -> p.getCreatedAt() != null && p.getCreatedAt().atZone(ZoneOffset.UTC).toLocalDate().equals(d))
                    .count();
            List<Parcel> del = parcels.stream()
                    .filter(p -> p.getDeliveredAt() != null && p.getDeliveredAt().atZone(ZoneOffset.UTC).toLocalDate().equals(d))
                    .toList();
            BigDecimal rev = del.stream().map(Parcel::getDeliveryFee).reduce(BigDecimal.ZERO, BigDecimal::add);
            trend.add(new DailyMetric(d.format(fmt), created, del.size(), rev));
        }
        return trend;
    }
}
