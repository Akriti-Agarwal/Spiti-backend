package org.project.spiti_valley.location.service;

import org.project.spiti_valley.auth.DTO.SosBroadcast;
import org.project.spiti_valley.auth.DTO.SosRequest;
import org.project.spiti_valley.auth.entity.SosAlert;
import org.project.spiti_valley.auth.repository.SosRepository;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import lombok.RequiredArgsConstructor;
import org.project.spiti_valley.auth.entity.Traveller;
import org.project.spiti_valley.auth.entity.Trip;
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

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;


@Service
@RequiredArgsConstructor
public class LocationService {


    private final LocationRepository locationRepository;
    private final TripRepository tripRepository;
    private final UserRepository userRepository;
    private final TripMemberRepository travellerRepository;
    private final SimpMessagingTemplate messagingTemplate;
    private final SosRepository sosRepository;

    public List<LocationResponse> getCurrentLocation(Long tripId) {

        Trip trip = tripRepository.findById(tripId)
                .orElseThrow(() -> new RuntimeException("Trip not found"));

        List<Traveller> travellers = travellerRepository.findByTrip(trip);

        List<LocationResponse> responses = new ArrayList<>();

        for (Traveller traveller : travellers) {

            User user = traveller.getUser();

            LocationUpdate location = locationRepository
                    .findTopByTripAndUserOrderByUpdatedAtDesc(trip, user)
                    .orElse(null);

            // Skip travellers who have not shared a GPS location yet
            if (location == null) {
                continue;
            }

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
            traveller.setOnline(true);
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
    public void sendSOS(Authentication authentication,
                        SosRequest request) {

        User user = userRepository
                .findByEmail(authentication.getName())
                .orElseThrow();

        SosAlert alert = new SosAlert();

        alert.setUser(user);
        alert.setLatitude(request.getLatitude());
        alert.setLongitude(request.getLongitude());
        alert.setLocationName(request.getLocationName());
        alert.setCreatedAt(LocalDateTime.now());

        sosRepository.save(alert);

        SosBroadcast broadcast =
                new SosBroadcast(
                        user.getName(),
                        request.getLatitude(),
                        request.getLongitude(),
                        request.getLocationName(),
                        LocalDateTime.now()
                );

        messagingTemplate.convertAndSend(
                "/topic/sos",
                broadcast
        );
    }
}