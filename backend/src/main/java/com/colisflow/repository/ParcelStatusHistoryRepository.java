package com.colisflow.repository;

import com.colisflow.entity.ParcelStatusHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ParcelStatusHistoryRepository extends JpaRepository<ParcelStatusHistory, Long> {
    List<ParcelStatusHistory> findByParcelIdOrderByCreatedAtAsc(Long parcelId);
}
