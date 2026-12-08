package org.project.spiti_valley.location.controller;


import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.project.spiti_valley.location.DTO.LocationRequest;
import org.project.spiti_valley.location.DTO.LocationResponse;
import org.project.spiti_valley.location.service.LocationService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;


@RestController
@RequestMapping("/api/location")
@RequiredArgsConstructor
public class LocationController {
    private final LocationService locationService;
    @GetMapping("/current/{tripId}")
    public ResponseEntity<List<LocationResponse>> getCurrentLocation(
            @PathVariable Long tripId
    ) {
        return ResponseEntity.ok(
                locationService.getCurrentLocation(tripId)
        );
    }
@PostMapping("/update/{tripId}")
public ResponseEntity<LocationResponse> updateLocation(
        @PathVariable Long tripId,
        @RequestBody LocationRequest request,
        Authentication authentication) {

    String email = authentication.getName();

    return ResponseEntity.ok(
            locationService.updateLocation(
                    email,
                    tripId,
                    request
            )
    );
}
    @GetMapping("/test")
    public ResponseEntity<?> test(Authentication authentication){

        System.out.println(
                "AUTH: " + authentication
        );

        return ResponseEntity.ok("OK");
    }

}