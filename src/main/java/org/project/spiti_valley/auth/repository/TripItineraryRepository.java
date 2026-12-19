package org.project.spiti_valley.auth.repository;

import org.project.spiti_valley.auth.entity.TripItinerary;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TripItineraryRepository extends JpaRepository<TripItinerary, Long> {
    Optional<TripItinerary> findByTrip_Id(Long tripId);
    boolean existsByTrip_Id(Long tripId);
}
