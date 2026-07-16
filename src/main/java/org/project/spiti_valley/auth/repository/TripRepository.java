package org.project.spiti_valley.auth.repository;

import org.project.spiti_valley.auth.entity.Trip;
import org.project.spiti_valley.auth.entity.TripStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface TripRepository extends JpaRepository<Trip,Long> {

    @Query("""
           SELECT t 
           FROM Trip t
           WHERE t.status = 'ACTIVE'
           """)
    Trip findActiveTrip();
    Trip findByStatus(TripStatus status);

    Trip findFirstByOrderByIdAsc();
}
