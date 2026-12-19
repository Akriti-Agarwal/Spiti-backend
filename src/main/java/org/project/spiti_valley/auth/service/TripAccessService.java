package org.project.spiti_valley.auth.service;

import lombok.RequiredArgsConstructor;
import org.project.spiti_valley.auth.entity.*;
import org.project.spiti_valley.auth.repository.TripMemberRepository;
import org.project.spiti_valley.auth.repository.TripRepository;
import org.project.spiti_valley.auth.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class TripAccessService {
    private final UserRepository users;
    private final TripRepository trips;
    private final TripMemberRepository memberships;

    public User user(String email) {
        return users.findByEmail(email).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }
    public boolean isPlatformAdmin(User user) { return user.getGlobalRole() == GlobalRole.PLATFORM_ADMIN; }
    public boolean isApprovedMember(User user, Long tripId) {
        return trips.findById(tripId).flatMap(t -> memberships.findByUserAndTrip(user, t))
                .map(m -> m.getMembershipStatus() == MembershipStatus.APPROVED).orElse(false);
    }
    public boolean isTripAdmin(User user, Long tripId) {
        return trips.findById(tripId).flatMap(t -> memberships.findByUserAndTrip(user, t))
                .map(m -> m.getMembershipStatus() == MembershipStatus.APPROVED && m.getTripRole() == TripRole.ADMIN).orElse(false);
    }
    public void requireApprovedMember(String email, Long tripId) {
        User user = user(email);
        if (!isPlatformAdmin(user) && !isApprovedMember(user, tripId)) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Approved membership required for this trip");
    }
    public void requireTripAdmin(String email, Long tripId) {
        User user = user(email);
        if (!isPlatformAdmin(user) && !isTripAdmin(user, tripId)) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Trip administrator access required");
    }
}
