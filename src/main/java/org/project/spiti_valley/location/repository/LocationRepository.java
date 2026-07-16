package org.project.spiti_valley.location.repository;


import org.project.spiti_valley.auth.entity.Trip;
import org.project.spiti_valley.location.entity.LocationUpdate;
import org.springframework.data.jpa.repository.JpaRepository;


public interface LocationRepository
        extends JpaRepository<LocationUpdate, Long> {


    LocationUpdate findTopByTripOrderByUpdatedAtDesc(Trip trip);


}