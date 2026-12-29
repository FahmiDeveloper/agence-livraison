package com.colisflow.repository;

import com.colisflow.entity.PickupRequest;
import com.colisflow.entity.enums.PickupStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PickupRequestRepository extends JpaRepository<PickupRequest, Long> {
    List<PickupRequest> findAllByOrderByCreatedAtDesc();
    List<PickupRequest> findByClientIdOrderByCreatedAtDesc(Long clientId);
    List<PickupRequest> findByAssignedCourierIdOrderByRequestedDateAscCreatedAtDesc(Long courierId);
    List<PickupRequest> findByStatusOrderByRequestedDateAsc(PickupStatus status);
    long countByStatus(PickupStatus status);
}
