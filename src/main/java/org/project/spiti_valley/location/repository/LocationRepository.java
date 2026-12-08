package org.project.spiti_valley.location.repository;


import org.project.spiti_valley.auth.entity.Trip;
import org.project.spiti_valley.auth.entity.User;
import org.project.spiti_valley.location.entity.LocationUpdate;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;


public interface LocationRepository
        extends JpaRepository<LocationUpdate, Long> {
    LocationUpdate findTopByTripOrderByUpdatedAtDesc(Trip trip);

    Optional<LocationUpdate> findTopByTripAndUserOrderByUpdatedAtDesc(
            Trip trip,
            User user
    );

}