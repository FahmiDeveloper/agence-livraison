package com.colisflow.repository;

import com.colisflow.entity.CashReconciliation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CashReconciliationRepository extends JpaRepository<CashReconciliation, Long> {
    List<CashReconciliation> findAllByOrderByCreatedAtDesc();
    List<CashReconciliation> findByCourierIdOrderByCreatedAtDesc(Long courierId);
}
