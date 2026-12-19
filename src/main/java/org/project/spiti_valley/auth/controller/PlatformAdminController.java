package org.project.spiti_valley.auth.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.project.spiti_valley.auth.DTO.TripSummaryDTO;
import org.project.spiti_valley.auth.DTO.TripWriteRequest;
import org.project.spiti_valley.auth.entity.*;
import org.project.spiti_valley.auth.repository.*;
import org.project.spiti_valley.auth.service.TripStatusService;
import org.project.spiti_valley.auth.service.ExpeditionStatusService;
import org.project.spiti_valley.auth.service.TripDeletionService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class PlatformAdminController {
    private final TripRepository trips;
    private final UserRepository users;
    private final TripMemberRepository memberships;
    private final TripItineraryRepository tripItineraries;
    private final TripStatusService tripStatusService;
    private final ExpeditionStatusService expeditionStatusService;
    private final TripDeletionService tripDeletionService;

    @GetMapping("/trips")
    public List<TripSummaryDTO> allTrips() { return trips.findAll().stream().map(TripSummaryDTO::from).toList(); }

    @PostMapping("/trips")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public TripSummaryDTO create(@Valid @RequestBody TripWriteRequest request) {
        if (request.endDate().isBefore(request.startDate())) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "End date must be on or after start date");
        Trip trip = new Trip(); apply(trip, request); tripStatusService.synchronize(trip);
        Trip saved = trips.save(trip);
        if (!tripItineraries.existsByTrip_Id(saved.getId())) {
            TripItinerary itinerary = new TripItinerary();
            itinerary.setTrip(saved);
            itinerary.setPublicationStatus(ItineraryPublicationStatus.DRAFT);
            tripItineraries.save(itinerary);
        }
        expeditionStatusService.getOrInitialize(saved.getId());
        return TripSummaryDTO.from(saved);
    }

    @DeleteMapping("/trips/{tripId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void permanentlyDelete(@PathVariable Long tripId) {
        tripDeletionService.delete(tripId);
    }

    @PutMapping("/trips/{tripId}")
    @Transactional
    public TripSummaryDTO update(@PathVariable Long tripId, @Valid @RequestBody TripWriteRequest request) {
        if (request.endDate().isBefore(request.startDate())) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "End date must be on or after start date");
        Trip trip = trip(tripId); apply(trip, request); tripStatusService.synchronize(trip); return TripSummaryDTO.from(trips.save(trip));
    }

    @PatchMapping("/trips/{tripId}/deactivate")
    @Transactional
    public TripSummaryDTO deactivate(@PathVariable Long tripId) { Trip trip = trip(tripId); trip.setStatus(TripStatus.INACTIVE); return TripSummaryDTO.from(trips.save(trip)); }

    @PatchMapping("/trips/{tripId}/reactivate")
    @Transactional
    public TripSummaryDTO reactivate(@PathVariable Long tripId) {
        Trip trip = trip(tripId);
        tripStatusService.reactivate(trip);
        return TripSummaryDTO.from(trips.save(trip));
    }

    @PostMapping("/trips/{tripId}/admins")
    @ResponseStatus(HttpStatus.CREATED)
    public Object assignAdmin(@PathVariable Long tripId, @RequestParam String email) {
        Trip trip = trip(tripId);
        User user = users.findByEmail(email).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        Traveller member = memberships.findByUserAndTrip(user, trip).orElseGet(Traveller::new);
        member.setTrip(trip); member.setUser(user); member.setTripRole(TripRole.ADMIN);
        member.setMembershipStatus(MembershipStatus.APPROVED);
        if (member.getJoined_at() == null) member.setJoined_at(java.time.LocalDateTime.now());
        return org.project.spiti_valley.auth.DTO.MembershipResponse.from(memberships.save(member));
    }

    @DeleteMapping("/trips/{tripId}/admins/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeAdmin(@PathVariable Long tripId, @PathVariable Integer userId) {
        Trip trip = trip(tripId); User user = user(userId);
        Traveller member = memberships.findByUserAndTrip(user, trip).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Trip admin not found"));
        if (member.getTripRole() != TripRole.ADMIN) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Trip admin not found");
        member.setTripRole(TripRole.TRAVELLER); memberships.save(member);
    }

    @GetMapping("/platform-admins")
    public List<Object> platformAdmins() { return users.findAll().stream().filter(u -> u.getGlobalRole() == GlobalRole.PLATFORM_ADMIN).map(u -> (Object) java.util.Map.of("userId", u.getId(), "name", u.getName(), "email", u.getEmail())).toList(); }

    @PostMapping("/platform-admins")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void promote(@RequestParam String email) { User user = users.findByEmail(email).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found")); user.setGlobalRole(GlobalRole.PLATFORM_ADMIN); users.save(user); }

    @DeleteMapping("/platform-admins/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void demote(@PathVariable Integer userId) {
        User user = user(userId);
        long admins = users.findAll().stream().filter(u -> u.getGlobalRole() == GlobalRole.PLATFORM_ADMIN).count();
        if (user.getGlobalRole() == GlobalRole.PLATFORM_ADMIN && admins <= 1) throw new ResponseStatusException(HttpStatus.CONFLICT, "Cannot remove the last Platform Admin");
        user.setGlobalRole(GlobalRole.USER); users.save(user);
    }

    private Trip trip(Long id) { return trips.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Trip not found")); }
    private User user(Integer id) { return users.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found")); }
    private void apply(Trip t, TripWriteRequest r) { t.setTitle(r.title()); t.setDestination(r.destination()); t.setDescription(r.description()); t.setStartDate(r.startDate()); t.setEndDate(r.endDate()); t.setCoverImage(r.coverImage()); }
}
