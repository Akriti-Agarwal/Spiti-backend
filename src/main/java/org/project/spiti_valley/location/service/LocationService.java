package org.project.spiti_valley.location.service;

import org.project.spiti_valley.auth.DTO.SosBroadcast;
import org.project.spiti_valley.auth.DTO.SosRequest;
import org.project.spiti_valley.auth.entity.SosAlert;
import org.project.spiti_valley.auth.repository.SosRepository;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import lombok.RequiredArgsConstructor;
import org.project.spiti_valley.auth.entity.Traveller;
import org.project.spiti_valley.auth.entity.Trip;
import org.project.spiti_valley.auth.entity.TripStatus;
import org.project.spiti_valley.auth.entity.User;
import org.project.spiti_valley.auth.repository.TripMemberRepository;
import org.project.spiti_valley.auth.repository.TripRepository;
import org.project.spiti_valley.auth.repository.UserRepository;
import org.project.spiti_valley.location.DTO.LocationRequest;
import org.project.spiti_valley.location.DTO.LocationResponse;
import org.project.spiti_valley.location.entity.LocationUpdate;
import org.project.spiti_valley.location.repository.LocationRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.project.spiti_valley.auth.service.TripAccessService;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.data.domain.PageRequest;
import org.springframework.beans.factory.annotation.Value;


@Service
@RequiredArgsConstructor
public class LocationService {

    @Value("${tripsync.location.stale-threshold:PT5M}")
    private java.time.Duration staleThreshold;


    private final LocationRepository locationRepository;
    private final TripRepository tripRepository;
    private final UserRepository userRepository;
    private final TripMemberRepository travellerRepository;
    private final SimpMessagingTemplate messagingTemplate;
    private final SosRepository sosRepository;
    private final TripAccessService tripAccess;

    public List<LocationResponse> getCurrentLocation(Long tripId) {

        tripAccess.requireApprovedMember(org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication().getName(), tripId);

        Trip trip = tripRepository.findById(tripId)
                .orElseThrow(() -> new RuntimeException("Trip not found"));

        List<LocationResponse> responses = new ArrayList<>();
        LocalDateTime staleBefore = LocalDateTime.now().minus(staleThreshold);
        for (LocationUpdate location : locationRepository.findLatestPerUserForTrip(tripId)) {
            Traveller traveller = travellerRepository.findByUserAndTrip(location.getUser(), trip).orElse(null);
            if (traveller == null || traveller.getMembershipStatus() != org.project.spiti_valley.auth.entity.MembershipStatus.APPROVED || !Boolean.TRUE.equals(traveller.getOnline())) continue;
            if (location.getUpdatedAt() == null || location.getUpdatedAt().isBefore(staleBefore)) { traveller.setOnline(false); travellerRepository.save(traveller); continue; }
            User user = location.getUser();

            responses.add(new LocationResponse(
                    user.getId(),
                    user.getName(),
                    user.getPfp(),
                    location.getLocationName(),
                    location.getLatitude(),
                    location.getLongitude(),
                    location.getSpeed(),
                    location.getHeading(),
                    traveller.getOnline(),
                    location.getUpdatedAt()
            ));
        }

        return responses;
    }

    public LocationResponse updateLocation(
            String email,
            Long tripId,
            LocationRequest request) {

        try {
            tripAccess.requireApprovedMember(email, tripId);
            requireTripWritable(tripId);
            if (request.getLatitude() == null || !Double.isFinite(request.getLatitude()) || request.getLatitude() < -90 || request.getLatitude() > 90 || request.getLongitude() == null || !Double.isFinite(request.getLongitude()) || request.getLongitude() < -180 || request.getLongitude() > 180) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Latitude or longitude is outside the valid range");

            System.out.println("\n==============================");
            System.out.println("UPDATE LOCATION CALLED");
            System.out.println("==============================");

            System.out.println("Email    : " + email);
            System.out.println("Trip ID  : " + tripId);
            System.out.println("Latitude : " + request.getLatitude());
            System.out.println("Longitude: " + request.getLongitude());

            // Logged-in user
            User user = userRepository.findByEmail(email)
                    .orElseThrow(() -> new RuntimeException("User not found"));

            System.out.println("User found: " + user.getName());

            // Trip
            Trip trip = tripRepository.findById(tripId)
                    .orElseThrow(() -> new RuntimeException("Trip not found"));

            System.out.println("Trip found: " + trip.getTitle());

            // Check membership
            Traveller traveller = travellerRepository
                    .findByUserAndTrip(user, trip)
                    .orElseThrow(() -> new RuntimeException("Traveller not found"));

            if (!Boolean.TRUE.equals(traveller.getOnline())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Start location sharing before sending updates");
            }

            System.out.println("Traveller found");

            // Create location
            LocationUpdate location = new LocationUpdate();

            location.setTrip(trip);
            location.setUser(user);

            location.setLocationName(request.getLocationName());
            location.setLatitude(request.getLatitude());
            location.setLongitude(request.getLongitude());
            location.setSpeed(request.getSpeed());
            location.setHeading(request.getHeading());

            location.setTimestamp(LocalDateTime.now());
            location.setUpdatedAt(LocalDateTime.now());

            System.out.println("Saving location...");

            LocationUpdate savedLocation =
                    locationRepository.save(location);

            System.out.println("Location saved. ID = " + savedLocation.getId());

            traveller.setCurrentSpeed(request.getSpeed());
            traveller.setLastUpdated(LocalDateTime.now());

            travellerRepository.save(traveller);

            System.out.println("Traveller updated");

            LocationResponse response = new LocationResponse(

                    savedLocation.getUser().getId(),

                    savedLocation.getUser().getName(),
                    savedLocation.getUser().getPfp(),
                    savedLocation.getLocationName(),

                    savedLocation.getLatitude(),
                    savedLocation.getLongitude(),

                    savedLocation.getSpeed(),
                    savedLocation.getHeading(),

                    traveller.getOnline(),

                    savedLocation.getUpdatedAt()
            );


            System.out.println("Broadcasting to topic: /topic/location/" + tripId);

            messagingTemplate.convertAndSend(
                    "/topic/location/" + tripId,
                    response
            );

            System.out.println("Broadcast successful");

            return response;

        } catch (Exception e) {

            System.out.println("LOCATION UPDATE FAILED");
            e.printStackTrace();

            throw e;
        }
    }

    public void stopSharing(String email, Long tripId) {
        tripAccess.requireApprovedMember(email, tripId);
        User user = userRepository.findByEmail(email).orElseThrow();
        Trip trip = tripRepository.findById(tripId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Trip not found"));
        Traveller traveller = travellerRepository.findByUserAndTrip(user, trip).orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Membership required"));
        traveller.setOnline(false);
        traveller.setLastUpdated(LocalDateTime.now());
        travellerRepository.save(traveller);
    }

    public void startSharing(String email, Long tripId) {
        tripAccess.requireApprovedMember(email, tripId);
        requireTripWritable(tripId);
        User user = userRepository.findByEmail(email).orElseThrow();
        Trip trip = tripRepository.findById(tripId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Trip not found"));
        Traveller traveller = travellerRepository.findByUserAndTrip(user, trip)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Membership required"));
        if (traveller.getMembershipStatus() != org.project.spiti_valley.auth.entity.MembershipStatus.APPROVED) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Approved membership required for this trip");
        }
        traveller.setOnline(true);
        traveller.setLastUpdated(LocalDateTime.now());
        travellerRepository.save(traveller);
    }

    public void handleDisconnect(String email, Long tripId) {
        // Disconnect cleanup is intentionally idempotent and retains all location history.
        try {
            stopSharing(email, tripId);
        } catch (ResponseStatusException ignored) {
            // Membership may have been revoked while the WebSocket was connected.
        }
    }
    public void sendSOS(Authentication authentication,
                        SosRequest request) {

        if (request.getTripId() == null || request.getLatitude() == null || !Double.isFinite(request.getLatitude()) || request.getLatitude() < -90 || request.getLatitude() > 90 || request.getLongitude() == null || !Double.isFinite(request.getLongitude()) || request.getLongitude() < -180 || request.getLongitude() > 180) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Trip and valid coordinates are required");

        tripAccess.requireApprovedMember(authentication.getName(), request.getTripId());
        requireTripWritable(request.getTripId());

        User user = userRepository
                .findByEmail(authentication.getName())
                .orElseThrow();

        SosAlert alert = new SosAlert();

        alert.setUser(user);
        alert.setTripId(request.getTripId());
        alert.setLatitude(request.getLatitude());
        alert.setLongitude(request.getLongitude());
        alert.setLocationName(request.getLocationName());
        alert.setCreatedAt(LocalDateTime.now());
        alert.setStatus(SosAlert.Status.ACTIVE);

        sosRepository.save(alert);

        SosBroadcast broadcast =
                new SosBroadcast(
                        request.getTripId(),
                        user.getName(),
                        request.getLatitude(),
                        request.getLongitude(),
                        request.getLocationName(),
                        LocalDateTime.now()
                );

        messagingTemplate.convertAndSend(
                "/topic/sos/" + request.getTripId(),
                broadcast
        );
    }

    private void requireTripWritable(Long tripId) {
        Trip trip = tripRepository.findById(tripId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Trip not found"));
        if (trip.getStatus() == TripStatus.COMPLETED || trip.getStatus() == TripStatus.INACTIVE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Trip is read-only");
        }
    }
}
