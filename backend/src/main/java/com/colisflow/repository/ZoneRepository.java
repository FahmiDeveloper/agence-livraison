package com.colisflow.repository;

import com.colisflow.entity.Zone;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ZoneRepository extends JpaRepository<Zone, Long> {
    Optional<Zone> findByNameIgnoreCase(String name);
    List<Zone> findByActiveTrueOrderByRegionAscNameAsc();
    List<Zone> findAllByOrderByRegionAscNameAsc();
}
