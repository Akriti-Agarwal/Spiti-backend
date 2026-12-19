package org.project.spiti_valley.auth.service;

import lombok.RequiredArgsConstructor;
import org.project.spiti_valley.auth.entity.*;
import org.project.spiti_valley.auth.repository.*;
import org.project.spiti_valley.location.repository.LocationArchiveRepository;
import org.project.spiti_valley.location.repository.LocationRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.dao.DataIntegrityViolationException;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TripDeletionService {
    private final TripRepository trips;
    private final TripMemberRepository members;
    private final ExpeditionStatusRepository statuses;
    private final SosRepository sosAlerts;
    private final LocationRepository locations;
    private final LocationArchiveRepository archivedLocations;
    private final TripItineraryRepository parents;
    private final ItineraryRepository days;

    @Transactional
    public void delete(Long tripId) {
        Trip trip = trips.findById(tripId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Trip not found"));

        if (members.countByTripId(tripId) > 0) block("trip memberships or join requests exist");
        if (locations.existsByTrip_Id(tripId) || archivedLocations.existsByTrip_Id(tripId)) block("location history exists");
        if (sosAlerts.existsByTripId(tripId)) block("SOS history exists");

        ExpeditionStatus status = statuses.findByTrip_Id(tripId);
        if (status != null && !isUnusedStatus(status)) block("expedition progress has been recorded");

        TripItinerary parent = parents.findByTrip_Id(tripId).orElse(null);
        List<Itinerary> legacyDays = days.findByTripId(tripId);
        if (parent == null && !legacyDays.isEmpty()) block("itinerary days exist without their parent itinerary");
        if (parent != null) {
            List<Itinerary> parentDays = days.findByItinerary_IdOrderBySortOrderAscDayNumberAsc(parent.getId());
            if (legacyDays.size() != parentDays.size()
                    || legacyDays.stream().anyMatch(day -> day.getItinerary() == null
                    || !parent.getId().equals(day.getItinerary().getId()))) {
                block("itinerary records have inconsistent trip and parent associations");
            }
            days.deleteAll(parentDays);
            parents.delete(parent);
        }
        if (status != null) statuses.delete(status);
        trips.delete(trip);
        try {
            trips.flush();
        } catch (DataIntegrityViolationException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Trip cannot be permanently deleted because another dependent record exists. Preserve the trip and its history.");
        }
    }

    private boolean isUnusedStatus(ExpeditionStatus status) {
        return status.getProgress() == 0 && status.getCurrentDay() == 1
                && Boolean.FALSE.equals(status.isCompleted());
    }

    private void block(String reason) {
        throw new ResponseStatusException(HttpStatus.CONFLICT,
                "Trip cannot be permanently deleted because " + reason + ". Preserve the trip and its history.");
    }
}
