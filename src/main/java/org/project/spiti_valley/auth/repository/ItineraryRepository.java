package org.project.spiti_valley.auth.repository;

import org.project.spiti_valley.auth.entity.Itinerary;
import org.project.spiti_valley.auth.entity.Trip;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ItineraryRepository extends JpaRepository<Itinerary, Long> {

    List<Itinerary> findByTripIdOrderByDayNumber(Long tripId);
    Optional<Itinerary> findByTripIdAndDayNumber(Long tripId, Integer dayNumber);
}