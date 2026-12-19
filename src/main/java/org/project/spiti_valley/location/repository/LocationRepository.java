package org.project.spiti_valley.location.repository;


import org.project.spiti_valley.auth.entity.Trip;
import org.project.spiti_valley.auth.entity.User;
import org.project.spiti_valley.location.entity.LocationUpdate;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;


public interface LocationRepository
        extends JpaRepository<LocationUpdate, Long> {
    boolean existsByTrip_Id(Long tripId);
    @org.springframework.data.jpa.repository.Query("select l from LocationUpdate l where l.trip.id = :tripId and l.updatedAt = (select max(x.updatedAt) from LocationUpdate x where x.trip.id = :tripId and x.user.id = l.user.id)")
    java.util.List<LocationUpdate> findLatestPerUserForTrip(@org.springframework.data.repository.query.Param("tripId") Long tripId);
    LocationUpdate findTopByTripOrderByUpdatedAtDesc(Trip trip);

    Optional<LocationUpdate> findTopByTripAndUserOrderByUpdatedAtDesc(
            Trip trip,
            User user
    );

}
