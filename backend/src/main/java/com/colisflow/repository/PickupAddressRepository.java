package com.colisflow.repository;

import com.colisflow.entity.PickupAddress;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PickupAddressRepository extends JpaRepository<PickupAddress, Long> {
    List<PickupAddress> findByClientIdOrderByDefaultAddressDescCreatedAtDesc(Long clientId);
    Optional<PickupAddress> findByIdAndClientId(Long id, Long clientId);
    Optional<PickupAddress> findFirstByClientIdAndDefaultAddressTrue(Long clientId);
}
