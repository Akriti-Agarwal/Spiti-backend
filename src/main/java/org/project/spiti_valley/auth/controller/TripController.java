package org.project.spiti_valley.auth.controller;

import lombok.RequiredArgsConstructor;
import org.project.spiti_valley.auth.DTO.TripSummaryDTO;
import org.project.spiti_valley.auth.entity.Itinerary;
import org.project.spiti_valley.auth.DTO.ItineraryDTO;
import org.project.spiti_valley.auth.entity.Trip;
import org.project.spiti_valley.auth.repository.ItineraryRepository;
import org.project.spiti_valley.auth.repository.TripRepository;
import org.project.spiti_valley.auth.service.TripAccessService;
import org.project.spiti_valley.auth.service.TripService;
import org.project.spiti_valley.auth.service.MemberService;
import org.project.spiti_valley.auth.service.ItineraryManagementService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;

@RestController
@RequiredArgsConstructor
public class TripController {
    private final TripService tripService;
    private final TripRepository trips;
    private final ItineraryRepository itineraries;
    private final TripAccessService access;
    private final MemberService memberService;
    private final ItineraryManagementService itineraryManagement;

    @GetMapping("/api/trips")
    public List<TripSummaryDTO> list() { return trips.findByStatusNotOrderByStartDateAsc(org.project.spiti_valley.auth.entity.TripStatus.INACTIVE).stream().map(TripSummaryDTO::from).toList(); }

    @GetMapping("/api/trips/{tripId}")
    public TripSummaryDTO details(@PathVariable Long tripId) {
        Trip trip = trips.findById(tripId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Trip not found"));
        if (trip.getStatus() == org.project.spiti_valley.auth.entity.TripStatus.INACTIVE) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Trip not found");
        return TripSummaryDTO.from(trip);
    }

    @GetMapping("/api/trips/{tripId}/itinerary")
    public List<ItineraryDTO> itinerary(@PathVariable Long tripId, Authentication auth) {
        Trip trip = trips.findById(tripId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Trip not found"));
        if (trip.getStatus() == org.project.spiti_valley.auth.entity.TripStatus.INACTIVE) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Trip not found");
        return itineraryManagement.publishedDays(tripId).stream().map(day -> new ItineraryDTO(day.id(), day.tripId(), day.dayNumber(), day.title(), day.description(), day.location(), day.image())).toList();
    }

    @GetMapping("/api/trips/{tripId}/dashboard")
    public Object dashboard(@PathVariable Long tripId, Authentication auth) {
        access.requireApprovedMember(auth.getName(), tripId);
        return tripService.getDashboard(tripId, auth.getName());
    }

    @GetMapping("/api/trips/{tripId}/members")
    public Object members(@PathVariable Long tripId, Authentication auth) {
        access.requireApprovedMember(auth.getName(), tripId);
        return memberService.getMembers(tripId);
    }

    // Backward-compatible primary-trip routes; multi-trip clients should use /api/trips/{tripId}.
    @GetMapping("/api/trip")
    public TripSummaryDTO legacyTrip(Authentication auth) {
        Trip trip = trips.findFirstByOrderByIdAsc();
        if (trip == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Trip not found");
        access.requireApprovedMember(auth.getName(), trip.getId());
        return TripSummaryDTO.from(trip);
    }
    @GetMapping("/api/trip/{id}")
    public TripSummaryDTO getTrip(@PathVariable Long id, Authentication auth) {
        access.requireApprovedMember(auth.getName(), id);
        return TripSummaryDTO.from(tripService.getTrip(id));
    }
    @GetMapping("/api/trip/{id}/itinerary")
    public List<ItineraryDTO> legacyItinerary(@PathVariable Long id, Authentication auth) { return itinerary(id, auth); }
}
