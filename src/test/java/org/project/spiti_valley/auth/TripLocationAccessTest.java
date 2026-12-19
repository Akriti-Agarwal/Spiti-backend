package org.project.spiti_valley.auth;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.project.spiti_valley.auth.entity.*;
import org.project.spiti_valley.auth.repository.TripMemberRepository;
import org.project.spiti_valley.auth.repository.TripRepository;
import org.project.spiti_valley.auth.repository.UserRepository;
import org.project.spiti_valley.auth.service.TripAccessService;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class TripLocationAccessTest {
    private UserRepository users;
    private TripRepository trips;
    private TripMemberRepository memberships;
    private TripAccessService access;
    private User user;
    private Trip trip;
    private Traveller member;

    @BeforeEach
    void setUp() {
        users = mock(UserRepository.class);
        trips = mock(TripRepository.class);
        memberships = mock(TripMemberRepository.class);
        access = new TripAccessService(users, trips, memberships);
        user = new User(); user.setEmail("traveller@example.com"); user.setGlobalRole(GlobalRole.USER);
        trip = new Trip();
        member = new Traveller(); member.setUser(user); member.setTrip(trip);
        when(users.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
        when(trips.findById(11L)).thenReturn(Optional.of(trip));
        when(memberships.findByUserAndTrip(user, trip)).thenReturn(Optional.of(member));
    }

    @Test
    void approvedMemberCanAccessOnlyTheirTripAndPendingMemberIsDenied() {
        member.setMembershipStatus(MembershipStatus.APPROVED);
        assertDoesNotThrow(() -> access.requireApprovedMember(user.getEmail(), 11L));
        assertThrows(ResponseStatusException.class, () -> access.requireApprovedMember(user.getEmail(), 12L));
        member.setMembershipStatus(MembershipStatus.PENDING);
        assertThrows(ResponseStatusException.class, () -> access.requireApprovedMember(user.getEmail(), 11L));
    }
}
