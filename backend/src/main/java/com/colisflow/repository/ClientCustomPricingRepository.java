package com.colisflow.repository;

import com.colisflow.entity.ClientCustomPricing;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ClientCustomPricingRepository extends JpaRepository<ClientCustomPricing, Long> {
    List<ClientCustomPricing> findByClientIdOrderByZoneNameAsc(Long clientId);
    Optional<ClientCustomPricing> findByClientIdAndZoneId(Long clientId, Long zoneId);
    void deleteByClientIdAndZoneId(Long clientId, Long zoneId);
}
