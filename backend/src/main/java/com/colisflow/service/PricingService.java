package com.colisflow.service;

import com.colisflow.dto.UserDtos.*;
import com.colisflow.entity.ClientCustomPricing;
import com.colisflow.entity.User;
import com.colisflow.entity.Zone;
import com.colisflow.exception.ApiException;
import com.colisflow.repository.ClientCustomPricingRepository;
import com.colisflow.repository.UserRepository;
import com.colisflow.repository.ZoneRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PricingService {

    private final ZoneRepository zoneRepository;
    private final ClientCustomPricingRepository customPricingRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;

    public record EffectiveFees(BigDecimal deliveryFee, BigDecimal returnFee, boolean custom) {}

    public EffectiveFees resolveFees(Long clientId, Zone zone) {
        if (clientId != null) {
            return customPricingRepository.findByClientIdAndZoneId(clientId, zone.getId())
                    .map(cp -> new EffectiveFees(cp.getDeliveryFee(), cp.getReturnFee(), true))
                    .orElse(new EffectiveFees(zone.getStandardDeliveryFee(), zone.getStandardReturnFee(), false));
        }
        return new EffectiveFees(zone.getStandardDeliveryFee(), zone.getStandardReturnFee(), false);
    }

    public List<ZoneResponse> listZones(boolean onlyActive) {
        List<Zone> zones = onlyActive
                ? zoneRepository.findByActiveTrueOrderByRegionAscNameAsc()
                : zoneRepository.findAllByOrderByRegionAscNameAsc();
        return zones.stream().map(this::toZoneResponse).toList();
    }

    @Transactional
    public ZoneResponse createZone(ZoneRequest req, User actor) {
        if (zoneRepository.findByNameIgnoreCase(req.name().trim()).isPresent()) {
            throw ApiException.conflict("Une zone avec ce nom existe déjà");
        }
        Zone zone = Zone.builder()
                .name(req.name().trim())
                .region(req.region().trim())
                .standardDeliveryFee(req.standardDeliveryFee())
                .standardReturnFee(req.standardReturnFee())
                .estimatedHours(req.estimatedHours())
                .active(req.active())
                .build();
        zone = zoneRepository.save(zone);
        auditService.log(actor, "ZONE_CREATED", "ZONE", String.valueOf(zone.getId()),
                "Zone créée: " + zone.getName() + " (" + zone.getStandardDeliveryFee() + " DT / " + zone.getStandardReturnFee() + " DT)");
        return toZoneResponse(zone);
    }

    @Transactional
    public ZoneResponse updateZone(Long id, ZoneRequest req, User actor) {
        Zone zone = zoneRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Zone introuvable"));
        zone.setName(req.name().trim());
        zone.setRegion(req.region().trim());
        zone.setStandardDeliveryFee(req.standardDeliveryFee());
        zone.setStandardReturnFee(req.standardReturnFee());
        zone.setEstimatedHours(req.estimatedHours());
        zone.setActive(req.active());
        zone = zoneRepository.save(zone);
        auditService.log(actor, "ZONE_UPDATED", "ZONE", String.valueOf(zone.getId()),
                "Tarif mis à jour: " + zone.getName() + " (" + zone.getStandardDeliveryFee() + " DT / " + zone.getStandardReturnFee() + " DT)");
        return toZoneResponse(zone);
    }

    public List<CustomPricingResponse> listCustomPricingForClient(Long clientId) {
        return customPricingRepository.findByClientIdOrderByZoneNameAsc(clientId)
                .stream().map(this::toCustomResponse).toList();
    }

    public List<CustomPricingResponse> listAllCustomPricing() {
        return customPricingRepository.findAll().stream().map(this::toCustomResponse).toList();
    }

    @Transactional
    public CustomPricingResponse upsertCustomPricing(CustomPricingRequest req, User actor) {
        User client = userRepository.findById(req.clientId())
                .orElseThrow(() -> ApiException.notFound("Client introuvable"));
        Zone zone = zoneRepository.findById(req.zoneId())
                .orElseThrow(() -> ApiException.notFound("Zone introuvable"));

        ClientCustomPricing pricing = customPricingRepository
                .findByClientIdAndZoneId(client.getId(), zone.getId())
                .orElse(ClientCustomPricing.builder().client(client).zone(zone).build());

        pricing.setDeliveryFee(req.deliveryFee());
        pricing.setReturnFee(req.returnFee());
        pricing = customPricingRepository.save(pricing);

        auditService.log(actor, "CUSTOM_PRICING_SET", "CLIENT_PRICING", String.valueOf(pricing.getId()),
                "Tarif VIP " + client.getFullName() + " - " + zone.getName() + ": " + req.deliveryFee() + " / " + req.returnFee() + " DT");
        return toCustomResponse(pricing);
    }

    @Transactional
    public void deleteCustomPricing(Long id, User actor) {
        ClientCustomPricing pricing = customPricingRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Tarif personnalisé introuvable"));
        customPricingRepository.delete(pricing);
        auditService.log(actor, "CUSTOM_PRICING_DELETED", "CLIENT_PRICING", String.valueOf(id),
                "Tarif personnalisé supprimé pour " + pricing.getClient().getFullName() + " - " + pricing.getZone().getName());
    }

    public ZoneResponse toZoneResponse(Zone z) {
        return new ZoneResponse(
                z.getId(), z.getName(), z.getRegion(),
                z.getStandardDeliveryFee(), z.getStandardReturnFee(),
                z.getEstimatedHours(), z.isActive()
        );
    }

    private CustomPricingResponse toCustomResponse(ClientCustomPricing cp) {
        return new CustomPricingResponse(
                cp.getId(),
                cp.getClient().getId(),
                cp.getClient().getCompanyName() != null ? cp.getClient().getCompanyName() : cp.getClient().getFullName(),
                cp.getZone().getId(),
                cp.getZone().getName(),
                cp.getDeliveryFee(),
                cp.getReturnFee(),
                cp.getZone().getStandardDeliveryFee(),
                cp.getZone().getStandardReturnFee()
        );
    }
}
