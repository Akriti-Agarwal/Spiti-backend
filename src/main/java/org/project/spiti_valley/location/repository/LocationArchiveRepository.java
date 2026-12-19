package org.project.spiti_valley.location.repository;

import org.project.spiti_valley.location.entity.Location;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LocationArchiveRepository extends JpaRepository<Location, Long> {
    boolean existsByTrip_Id(Long tripId);
}
