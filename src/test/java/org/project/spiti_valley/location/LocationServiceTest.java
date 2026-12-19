package org.project.spiti_valley.location;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.project.spiti_valley.auth.entity.MembershipStatus;
import org.project.spiti_valley.auth.entity.Traveller;
import org.project.spiti_valley.auth.entity.Trip;
import org.project.spiti_valley.auth.entity.User;
import org.project.spiti_valley.auth.repository.SosRepository;
import org.project.spiti_valley.auth.repository.TripMemberRepository;
import org.project.spiti_valley.auth.repository.TripRepository;
import org.project.spiti_valley.auth.repository.UserRepository;
import org.project.spiti_valley.auth.service.TripAccessService;
import org.project.spiti_valley.location.DTO.LocationRequest;
import org.project.spiti_valley.location.entity.LocationUpdate;
import org.project.spiti_valley.location.repository.LocationRepository;
import org.project.spiti_valley.location.service.LocationService;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class LocationServiceTest {
    private LocationRepository locations;
    private TripRepository trips;
    private UserRepository users;
    private TripMemberRepository memberships;
    private TripAccessService access;
    private SimpMessagingTemplate messaging;
    private LocationService service;
    private User user;
    private Trip trip;
    private Traveller membership;

    @BeforeEach
    void setUp() {
        locations = mock(LocationRepository.class);
        trips = mock(TripRepository.class);
        users = mock(UserRepository.class);
        memberships = mock(TripMemberRepository.class);
        access = mock(TripAccessService.class);
        messaging = mock(SimpMessagingTemplate.class);
        service = new LocationService(locations, trips, users, memberships, messaging, mock(SosRepository.class), access);
        org.springframework.test.util.ReflectionTestUtils.setField(service, "staleThreshold", Duration.ofMinutes(5));
        user = new User(); user.setId(12); user.setEmail("member@example.com"); user.setName("Member");
        trip = new Trip();
        membership = new Traveller(); membership.setUser(user); membership.setTrip(trip); membership.setMembershipStatus(MembershipStatus.APPROVED); membership.setOnline(false);
        when(users.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
        when(trips.findById(5L)).thenReturn(Optional.of(trip));
        when(memberships.findByUserAndTrip(user, trip)).thenReturn(Optional.of(membership));
    }

    @Test
    void rejectsMissingAndOutOfRangeCoordinates() {
        LocationRequest missing = request(null, 0d);
        assertThrows(ResponseStatusException.class, () -> service.updateLocation(user.getEmail(), 5L, missing));
        LocationRequest invalidLat = request(90.01, 0d);
        assertThrows(ResponseStatusException.class, () -> service.updateLocation(user.getEmail(), 5L, invalidLat));
        LocationRequest invalidLon = request(0d, -180.01);
        assertThrows(ResponseStatusException.class, () -> service.updateLocation(user.getEmail(), 5L, invalidLon));
        verify(locations, never()).save(any());
    }

    @Test
    void explicitStartAllowsUpdatesAndStopPreventsFurtherUpdates() {
        service.startSharing(user.getEmail(), 5L);
        assertTrue(membership.getOnline());
        when(locations.save(any())).thenAnswer(inv -> {
            LocationUpdate l = inv.getArgument(0); l.setId(1L); return l;
        });
        service.updateLocation(user.getEmail(), 5L, request(45d, 80d));
        verify(messaging).convertAndSend(eq("/topic/location/5"), any(org.project.spiti_valley.location.DTO.LocationResponse.class));
        verify(messaging, never()).convertAndSend(eq("/topic/location/6"), any(org.project.spiti_valley.location.DTO.LocationResponse.class));
        service.stopSharing(user.getEmail(), 5L);
        assertFalse(membership.getOnline());
        assertThrows(ResponseStatusException.class, () -> service.updateLocation(user.getEmail(), 5L, request(45d, 80d)));
    }

    @Test
    void accessCheckRejectsUnauthorizedAndPendingMember() {
        doThrow(new ResponseStatusException(org.springframework.http.HttpStatus.FORBIDDEN)).when(access).requireApprovedMember(user.getEmail(), 5L);
        assertThrows(ResponseStatusException.class, () -> service.startSharing(user.getEmail(), 5L));
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(user.getEmail(), "n/a"));
        assertThrows(ResponseStatusException.class, () -> service.getCurrentLocation(5L));
        SecurityContextHolder.clearContext();
        verify(memberships, never()).save(any());
    }

    @Test
    void retrievalOnlyQueriesRequestedTripAndMarksStaleMembersOffline() {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(user.getEmail(), "n/a"));
        membership.setOnline(true);
        LocationUpdate stale = new LocationUpdate();
        stale.setUser(user); stale.setUpdatedAt(LocalDateTime.now().minusMinutes(10));
        when(locations.findLatestPerUserForTrip(5L)).thenReturn(List.of(stale));
        when(memberships.findByUserAndTrip(user, trip)).thenReturn(Optional.of(membership));
        assertTrue(service.getCurrentLocation(5L).isEmpty());
        assertFalse(membership.getOnline());
        verify(locations).findLatestPerUserForTrip(5L);
        verify(locations, never()).findAll();
        SecurityContextHolder.clearContext();
    }

    private LocationRequest request(Double latitude, Double longitude) {
        LocationRequest request = new LocationRequest(); request.setLatitude(latitude); request.setLongitude(longitude); return request;
    }
}
