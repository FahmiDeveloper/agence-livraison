package com.colisflow.repository;

import com.colisflow.entity.Parcel;
import com.colisflow.entity.enums.ParcelStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ParcelRepository extends JpaRepository<Parcel, Long>, JpaSpecificationExecutor<Parcel> {
    Optional<Parcel> findByTrackingCodeIgnoreCase(String trackingCode);
    boolean existsByTrackingCodeIgnoreCase(String trackingCode);
    List<Parcel> findByClientIdOrderByCreatedAtDesc(Long clientId);
    List<Parcel> findByCourierIdOrderByCreatedAtDesc(Long courierId);
    List<Parcel> findByCourierIdAndStatusInOrderByUpdatedAtDesc(Long courierId, Collection<ParcelStatus> statuses);
    List<Parcel> findByStatusOrderByUpdatedAtDesc(ParcelStatus status);
    List<Parcel> findByStatusInOrderByUpdatedAtDesc(Collection<ParcelStatus> statuses);
    List<Parcel> findByClientIdAndStatusInAndInvoiceIsNull(Long clientId, Collection<ParcelStatus> statuses);
    List<Parcel> findByCourierIdAndStatusAndReconciliationIsNull(Long courierId, ParcelStatus status);
    List<Parcel> findByCourierIdAndStatusInAndReconciliationIsNull(Long courierId, Collection<ParcelStatus> statuses);
    List<Parcel> findByInvoiceIdOrderByCreatedAtAsc(Long invoiceId);
    List<Parcel> findByReconciliationIdOrderByDeliveredAtAsc(Long reconciliationId);
    long countByStatus(ParcelStatus status);
    long countByClientIdAndStatus(Long clientId, ParcelStatus status);
    long countByClientId(Long clientId);

    @Query("SELECT p.status, COUNT(p) FROM Parcel p GROUP BY p.status")
    List<Object[]> countGroupedByStatus();

    @Query("SELECT p.status, COUNT(p) FROM Parcel p WHERE p.client.id = :clientId GROUP BY p.status")
    List<Object[]> countGroupedByStatusForClient(@Param("clientId") Long clientId);

    @Query("SELECT p FROM Parcel p LEFT JOIN FETCH p.zone LEFT JOIN FETCH p.client LEFT JOIN FETCH p.courier WHERE p.trackingCode = :code")
    Optional<Parcel> findWithDetailsByTrackingCode(@Param("code") String code);
}
