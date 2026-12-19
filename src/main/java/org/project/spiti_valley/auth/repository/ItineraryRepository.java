package org.project.spiti_valley.auth.repository;

import org.project.spiti_valley.auth.entity.Itinerary;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ItineraryRepository extends JpaRepository<Itinerary, Long> {

    List<Itinerary> findByTripIdOrderBySortOrderAscDayNumberAsc(Long tripId);
    List<Itinerary> findByItinerary_IdOrderBySortOrderAscDayNumberAsc(Long itineraryId);
    List<Itinerary> findByTripIdOrderByDayNumber(Long tripId);
    Optional<Itinerary> findByTripIdAndDayNumber(Long tripId, Integer dayNumber);
    Optional<Itinerary> findByIdAndItinerary_Trip_Id(Long id, Long tripId);
    List<Itinerary> findByItinerary_Trip_IdOrderBySortOrderAscDayNumberAsc(Long tripId);
    List<Itinerary> findByTripId(Long tripId);
}
