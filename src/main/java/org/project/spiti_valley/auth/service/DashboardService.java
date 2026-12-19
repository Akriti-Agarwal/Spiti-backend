package org.project.spiti_valley.auth.service;

import lombok.AllArgsConstructor;
import org.project.spiti_valley.auth.DTO.DashboardResponseDTO;
import org.project.spiti_valley.auth.entity.*;
import org.project.spiti_valley.auth.repository.*;
import org.project.spiti_valley.location.DTO.LocationResponse;
import org.project.spiti_valley.location.entity.LocationUpdate;
import org.project.spiti_valley.location.repository.LocationRepository;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;


@AllArgsConstructor
@Service
public class DashboardService {


    private final TripRepository tripRepository;
    private final TripMemberRepository tripMemberRepository;
    private final ItineraryRepository itineraryRepository;
    private final ExpeditionStatusRepository expeditionStatusRepository;
    private final UserRepository userRepository;
    private final LocationRepository locationRepository;
    private final TripAccessService tripAccessService;
    private final ExpeditionStatusService expeditionStatusService;



    public DashboardResponseDTO getDashboard(Long tripId, String email) {


        // 1. Get expedition

        Trip trip = tripRepository.findById(tripId).orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND, "Trip not found"));


        tripAccessService.requireApprovedMember(email, tripId);



        // 2. Latest location (can be null)

        LocationUpdate location =
                locationRepository
                        .findTopByTripOrderByUpdatedAtDesc(trip);



        System.out.println(
                "LOCATION OBJECT = " + location
        );




        // 3. Logged in user

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));



        Traveller traveller = tripMemberRepository.findByUserAndTrip(user, trip).orElse(null);




        // 4. Member count

        int members =
                tripMemberRepository.countByTripId(trip.getId());





        // 5. Expedition status

        ExpeditionStatus expeditionStatus = expeditionStatusService.getOrInitialize(trip.getId());





        int totalDays = 7;


        int currentDay =
                expeditionStatus.getCurrentDay();



        int progress =
                expeditionStatus.getProgress();



        Boolean completed =
                expeditionStatus.isCompleted();




        LocalDateTime updatedAt = null;



        String currentLocation =
                "Location not available";




        if(location != null){

            currentLocation =
                    location.getLocationName();


            updatedAt =
                    location.getUpdatedAt();

        }






        // 6. Current itinerary

        Itinerary currentItinerary =
                itineraryRepository
                        .findByTripIdAndDayNumber(
                                trip.getId(),
                                currentDay
                        )
                        .orElse(null);






        // 7. Next itinerary

        Itinerary nextItinerary =
                itineraryRepository
                        .findByTripIdAndDayNumber(
                                trip.getId(),
                                currentDay + 1
                        )
                        .orElse(null);



        Integer nextDay = null;

        String nextTitle = null;

        String nextLocation = null;



        if(nextItinerary != null){

            nextDay =
                    nextItinerary.getDayNumber();


            nextTitle =
                    nextItinerary.getTitle();


            nextLocation =
                    nextItinerary.getLocation();

        }




        String weather = "Sunny";







        // 8. Location response

        LocationResponse locationResponse = null;



        if(location != null){


            locationResponse =
                    new LocationResponse(
                            user.getId(),
                            location.getUser().getName(),

                            location.getUser().getPfp(),

                            location.getLocationName(),

                            location.getLatitude(),

                            location.getLongitude(),

                            location.getSpeed(),

                            location.getHeading(),

                            true,

                            location.getUpdatedAt()

                    );


        }






        // 9. Final response

        return new DashboardResponseDTO(

                trip.getId(),

                trip.getTitle(),

                trip.getDestination(),

                trip.getStatus(),

                trip.getCoverImage(),

                currentLocation,

                weather,

                completed,

                currentDay,

                totalDays,

                progress,

                user.getName(),

                traveller == null ? GlobalRole.PLATFORM_ADMIN.name() : traveller.getTripRole().name(),

                user.getPfp(),

                members,

                nextDay,

                nextTitle,

                nextLocation,

                updatedAt,

                locationResponse

        );

    }

    @Deprecated
    public DashboardResponseDTO getDashboard(String email) {
        Trip active = tripRepository.findActiveTrip();
        if (active == null) throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND, "No active trip found");
        return getDashboard(active.getId(), email);
    }

}
