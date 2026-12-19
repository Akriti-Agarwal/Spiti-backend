package org.project.spiti_valley.auth.service;

import lombok.RequiredArgsConstructor;
import org.project.spiti_valley.auth.entity.Itinerary;
import org.project.spiti_valley.auth.entity.Traveller;
import org.project.spiti_valley.auth.entity.Trip;
import org.project.spiti_valley.auth.repository.ItineraryRepository;
import org.project.spiti_valley.auth.repository.TripMemberRepository;
import org.project.spiti_valley.auth.repository.TripRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class TripService {
    private final TripRepository tripRepository;
    private final TripMemberRepository tripMemberRepository;
    private final ItineraryRepository itineraryRepository;
    private final DashboardService dashboardService;


    public Trip getTrip(Long id) {
        return tripRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Trip not found"));
    }
    public List<Traveller> getMembers(Long id) {

        Trip trip = tripRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Trip not found"));

        return tripMemberRepository.findByTrip(trip);
    }
    public List<Itinerary> getTripItinerary(Long tripId){
        return itineraryRepository.findByTripIdOrderByDayNumber(tripId);
    }

    public org.project.spiti_valley.auth.DTO.DashboardResponseDTO getDashboard(Long tripId, String email) {
        return dashboardService.getDashboard(tripId, email);
    }
}
