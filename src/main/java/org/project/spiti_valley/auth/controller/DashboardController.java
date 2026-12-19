package org.project.spiti_valley.auth.controller;


import lombok.RequiredArgsConstructor;
import org.project.spiti_valley.auth.DTO.DashboardResponseDTO;
import org.project.spiti_valley.auth.service.DashboardService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.project.spiti_valley.auth.service.TripAccessService;
import org.project.spiti_valley.auth.repository.TripRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;


@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
public class DashboardController {


    private final DashboardService dashboardService;
    private final TripRepository tripRepository;
    private final TripAccessService tripAccessService;
    @GetMapping
    public DashboardResponseDTO getDashboard(

            Authentication authentication) {

        String email = authentication.getName();


        var trip = tripRepository.findFirstByOrderByIdAsc();
        Long tripId = trip == null ? null : trip.getId();
        if (tripId == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Trip not found");
        tripAccessService.requireApprovedMember(email, tripId);
        return dashboardService.getDashboard(tripId, email);
    }


}
