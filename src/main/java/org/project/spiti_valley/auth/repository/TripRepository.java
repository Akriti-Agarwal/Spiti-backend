package org.project.spiti_valley.auth.repository;

import org.project.spiti_valley.auth.entity.Trip;
import org.project.spiti_valley.auth.entity.TripStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface TripRepository extends JpaRepository<Trip,Long> {
    List<Trip> findAllByOrderByStartDateAsc();
    List<Trip> findByStatusNotOrderByStartDateAsc(TripStatus status);

    @Query("SELECT t FROM Trip t WHERE t.status IS NULL OR t.status <> :excludedStatus")
    List<Trip> findAllEligibleForStatusSync(@Param("excludedStatus") TripStatus excludedStatus);

    @Query("""
           SELECT t 
           FROM Trip t
           WHERE t.status = 'ACTIVE'
           """)
    Trip findActiveTrip();
    Trip findByStatus(TripStatus status);

    Trip findFirstByOrderByIdAsc();
}
