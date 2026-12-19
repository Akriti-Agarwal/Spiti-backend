package org.project.spiti_valley.auth.service;

import lombok.RequiredArgsConstructor;
import org.project.spiti_valley.auth.DTO.*;
import org.project.spiti_valley.auth.entity.*;
import org.project.spiti_valley.auth.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class ItineraryManagementService {
    private final TripRepository trips;
    private final TripItineraryRepository parents;
    private final ItineraryRepository days;

    @Transactional(readOnly = true)
    public ItineraryAdminDTO get(Long tripId) {
        TripItinerary parent = parent(tripId);
        return dto(parent, days.findByItinerary_Trip_IdOrderBySortOrderAscDayNumberAsc(tripId));
    }

    @Transactional
    public ItineraryDayDTO create(Long tripId, ItineraryDayRequest request) {
        TripItinerary parent = parent(tripId);
        Itinerary day = new Itinerary();
        apply(day, request);
        day.setSortOrder(nextSortOrder(tripId));
        day.setItinerary(parent);
        return ItineraryDayDTO.from(days.save(day));
    }

    @Transactional
    public ItineraryDayDTO update(Long tripId, Long dayId, ItineraryDayRequest request) {
        TripItinerary parent = parent(tripId);
        Itinerary day = day(tripId, dayId);
        if (day.getItinerary() != parent) throw conflict("Day parent does not match this trip");
        apply(day, request);
        return ItineraryDayDTO.from(days.save(day));
    }

    @Transactional
    public void delete(Long tripId, Long dayId) {
        parent(tripId);
        days.delete(day(tripId, dayId));
    }

    @Transactional
    public ItineraryAdminDTO reorder(Long tripId, List<Long> orderedIds) {
        TripItinerary parent = parent(tripId);
        List<Itinerary> current = days.findByItinerary_Trip_IdOrderBySortOrderAscDayNumberAsc(tripId);
        if (orderedIds == null || orderedIds.stream().anyMatch(Objects::isNull) || orderedIds.size() != current.size()
                || new HashSet<>(orderedIds).size() != orderedIds.size()) {
            throw bad("Order must contain each existing day ID exactly once");
        }
        Map<Long, Itinerary> byId = new HashMap<>();
        current.forEach(day -> byId.put(day.getId(), day));
        if (!byId.keySet().equals(new HashSet<>(orderedIds))) throw bad("Order contains missing or foreign day IDs");
        for (int i = 0; i < orderedIds.size(); i++) byId.get(orderedIds.get(i)).setSortOrder(i + 1);
        days.saveAll(current);
        return dto(parent, days.findByItinerary_Trip_IdOrderBySortOrderAscDayNumberAsc(tripId));
    }

    @Transactional
    public ItineraryAdminDTO publish(Long tripId) {
        TripItinerary parent = parent(tripId);
        parent.setPublicationStatus(ItineraryPublicationStatus.PUBLISHED);
        if (parent.getPublishedAt() == null) parent.setPublishedAt(LocalDateTime.now());
        parents.save(parent);
        return get(tripId);
    }

    @Transactional
    public ItineraryAdminDTO unpublish(Long tripId) {
        TripItinerary parent = parent(tripId);
        parent.setPublicationStatus(ItineraryPublicationStatus.DRAFT);
        parent.setPublishedAt(null);
        parents.save(parent);
        return get(tripId);
    }

    @Transactional(readOnly = true)
    public List<ItineraryDayDTO> publishedDays(Long tripId) {
        Trip trip = trips.findById(tripId).orElseThrow(() -> notFound("Trip not found"));
        if (trip.getStatus() == TripStatus.INACTIVE) throw notFound("Trip not found");
        TripItinerary parent = parents.findByTrip_Id(tripId).orElseThrow(() -> notFound("Itinerary not found"));
        if (parent.getPublicationStatus() != ItineraryPublicationStatus.PUBLISHED) return List.of();
        return days.findByItinerary_Trip_IdOrderBySortOrderAscDayNumberAsc(tripId).stream().map(ItineraryDayDTO::from).toList();
    }

    private TripItinerary parent(Long tripId) {
        if (!trips.existsById(tripId)) throw notFound("Trip not found");
        return parents.findByTrip_Id(tripId).orElseThrow(() -> conflict("Trip has no parent itinerary; create one through the approved data workflow"));
    }
    private Itinerary day(Long tripId, Long dayId) {
        return days.findByIdAndItinerary_Trip_Id(dayId, tripId).orElseThrow(() -> notFound("Itinerary day not found"));
    }
    private int nextSortOrder(Long tripId) {
        return days.findByItinerary_Trip_IdOrderBySortOrderAscDayNumberAsc(tripId).stream()
                .mapToInt(Itinerary::getSortOrder).max().orElse(0) + 1;
    }
    private void apply(Itinerary day, ItineraryDayRequest request) {
        day.setDayNumber(request.dayNumber()); day.setTitle(request.title()); day.setDescription(request.description());
        day.setLocation(request.location()); day.setImage(request.image()); day.setStartingLocation(request.startingLocation());
        day.setDestination(request.destination()); day.setActivities(request.activities()); day.setOvernightStay(request.overnightStay());
    }
    private ItineraryAdminDTO dto(TripItinerary parent, List<Itinerary> items) {
        return ItineraryAdminDTO.from(parent, items.stream().map(ItineraryDayDTO::from).toList());
    }
    private ResponseStatusException notFound(String message) { return new ResponseStatusException(HttpStatus.NOT_FOUND, message); }
    private ResponseStatusException bad(String message) { return new ResponseStatusException(HttpStatus.BAD_REQUEST, message); }
    private ResponseStatusException conflict(String message) { return new ResponseStatusException(HttpStatus.CONFLICT, message); }
}
