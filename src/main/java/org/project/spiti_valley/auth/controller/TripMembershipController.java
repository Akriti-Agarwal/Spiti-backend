package org.project.spiti_valley.auth.controller;

import lombok.RequiredArgsConstructor;
import org.project.spiti_valley.auth.service.TripMembershipService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.project.spiti_valley.auth.DTO.MembershipResponse;
import java.util.List;

@RestController
@RequestMapping("/api/trips")
@RequiredArgsConstructor
public class TripMembershipController {

    private final TripMembershipService tripMembershipService;

    @GetMapping("/my-requests")
    public List<org.project.spiti_valley.auth.DTO.MyTripRequestDTO> myRequests(Authentication auth) {
        return tripMembershipService.myRequests(auth.getName());
    }

    @GetMapping("/{tripId}/membership")
    public MembershipResponse membership(@PathVariable Long tripId, Authentication auth) {
        return tripMembershipService.membership(tripId, auth.getName());
    }

    // User requests to join a trip
    @PostMapping("/{tripId}/join-requests")
    public ResponseEntity<MembershipResponse> requestToJoin(
            @PathVariable Long tripId,
            Authentication authentication) {

        return ResponseEntity.status(HttpStatus.CREATED).body(tripMembershipService.requestToJoin(
                tripId, authentication.getName()));
    }

    // Admin views pending requests
    @GetMapping("/{tripId}/join-requests")
    public List<MembershipResponse> getPendingRequests(
            @PathVariable Long tripId,
            Authentication authentication) {

        return tripMembershipService.getPendingRequests(
                tripId, authentication.getName());
    }

    // Admin approves a request
    @PostMapping("/join-requests/{membershipId}/approve")
    public MembershipResponse approveRequest(
            @PathVariable Integer membershipId,
            Authentication authentication) {

        return tripMembershipService.approveRequest(
                membershipId, authentication.getName());
    }

    // Admin rejects a request
    @PostMapping("/join-requests/{membershipId}/reject")
    public MembershipResponse rejectRequest(
            @PathVariable Integer membershipId,
            Authentication authentication) {

        return tripMembershipService.rejectRequest(
                membershipId, authentication.getName());
    }
}
