package org.project.spiti_valley.auth;

import org.project.spiti_valley.auth.service.TripDeletionService;
import org.junit.jupiter.api.Test;
import org.project.spiti_valley.auth.entity.*;
import org.project.spiti_valley.auth.repository.*;
import org.project.spiti_valley.auth.service.*;
import org.project.spiti_valley.auth.controller.PlatformAdminController;
import org.project.spiti_valley.auth.controller.TripController;
import org.project.spiti_valley.auth.DTO.TripWriteRequest;
import org.project.spiti_valley.auth.DTO.ItineraryDTO;
import org.project.spiti_valley.auth.DTO.SosRequest;
import org.project.spiti_valley.auth.service.MemberService;
import org.project.spiti_valley.location.repository.LocationRepository;
import org.project.spiti_valley.auth.repository.SosRepository;
import org.project.spiti_valley.location.service.LocationService;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.http.HttpStatus;
import org.project.spiti_valley.auth.repository.TripItineraryRepository;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ExpeditionAndDashboardFixTest {
    @Test
    void creatingTripInitializesExpeditionStatus() {
        TripRepository trips = mock(TripRepository.class);
        ExpeditionStatusRepository statuses = mock(ExpeditionStatusRepository.class);
        TripStatusService tripStatus = mock(TripStatusService.class);
        TripMemberRepository memberships = mock(TripMemberRepository.class);
        UserRepository users = mock(UserRepository.class);
        ExpeditionStatusService expeditionStatus = new ExpeditionStatusService(statuses, trips);
        when(trips.save(any(Trip.class))).thenAnswer(call -> {
            Trip trip = call.getArgument(0); trip.setId(21L); return trip;
        });
        TripItineraryRepository tripItineraries = mock(TripItineraryRepository.class);
        when(tripItineraries.findByTrip_Id(21L)).thenReturn(Optional.empty());

        when(tripItineraries.save(any(TripItinerary.class)))
                .thenAnswer(call -> call.getArgument(0));
        Trip persisted = new Trip(); persisted.setId(21L);
        when(trips.findById(21L)).thenReturn(Optional.of(persisted));
        when(statuses.findByTrip_Id(21L)).thenReturn(null);
        when(statuses.save(any(ExpeditionStatus.class))).thenAnswer(call -> call.getArgument(0));
//        PlatformAdminController controller = new PlatformAdminController(trips, users, memberships, tripStatus, expeditionStatus);
        TripDeletionService tripDeletionService = mock(TripDeletionService.class);
        PlatformAdminController controller =
                new PlatformAdminController(trips, users, memberships, tripItineraries, tripStatus, expeditionStatus , tripDeletionService);
        controller.create(new TripWriteRequest("Test", "Spiti", "", LocalDate.now(), LocalDate.now().plusDays(1), null));

        verify(statuses).save(argThat(status -> status.getTrip().getId().equals(21L)));
    }

    @Test
    void missingStatusIsInitializedAndGetStatusDoesNotThrow() {
        TripRepository trips = mock(TripRepository.class);
        ExpeditionStatusRepository statuses = mock(ExpeditionStatusRepository.class);
        Trip trip = new Trip();
        when(trips.findById(4L)).thenReturn(Optional.of(trip));
        when(statuses.findByTrip_Id(4L)).thenReturn(null);
        when(statuses.save(any(ExpeditionStatus.class))).thenAnswer(call -> call.getArgument(0));
        ExpeditionStatusService service = new ExpeditionStatusService(statuses, trips);

        var response = service.getStatus(4L);

        assertEquals(1, response.getCurrentDay());
        verify(statuses).save(argThat(status -> status.getTrip() == trip && !status.isCompleted()));
    }

    @Test
    void missingTripStatusIsNotReportedAsUnauthorized() {
        TripRepository trips = mock(TripRepository.class);
        ExpeditionStatusRepository statuses = mock(ExpeditionStatusRepository.class);
        when(trips.findById(9L)).thenReturn(Optional.empty());
        ExpeditionStatusService service = new ExpeditionStatusService(statuses, trips);

        ResponseStatusException error = assertThrows(ResponseStatusException.class, () -> service.getStatus(9L));
        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
    }

    @Test
    void platformAdminDashboardWorksWithoutTraveller() {
        TripRepository trips = mock(TripRepository.class);
        TripMemberRepository memberships = mock(TripMemberRepository.class);
        ItineraryRepository itineraries = mock(ItineraryRepository.class);
        ExpeditionStatusRepository statuses = mock(ExpeditionStatusRepository.class);
        UserRepository users = mock(UserRepository.class);
        LocationRepository locations = mock(LocationRepository.class);
        TripAccessService access = mock(TripAccessService.class);
        ExpeditionStatusService statusService = mock(ExpeditionStatusService.class);
        Trip trip = new Trip(); trip.setId(5L); trip.setTitle("Valley");
        User admin = new User(); admin.setEmail("admin@example.com"); admin.setGlobalRole(GlobalRole.PLATFORM_ADMIN);
        when(trips.findById(5L)).thenReturn(Optional.of(trip));
        when(users.findByEmail(admin.getEmail())).thenReturn(Optional.of(admin));
        when(memberships.findByUserAndTrip(admin, trip)).thenReturn(Optional.empty());
        when(statusService.getOrInitialize(5L)).thenReturn(new ExpeditionStatus());
        DashboardService dashboard = new DashboardService(trips, memberships, itineraries, statuses, users, locations, access, statusService);

        var response = dashboard.getDashboard(5L, admin.getEmail());

        assertEquals("PLATFORM_ADMIN", response.getUserRole());
        verify(access).requireApprovedMember(admin.getEmail(), 5L);
    }

    @Test
    void dashboardRequiresApprovedMembership() {
        TripRepository trips = mock(TripRepository.class);
        TripMemberRepository memberships = mock(TripMemberRepository.class);
        ItineraryRepository itineraries = mock(ItineraryRepository.class);
        ExpeditionStatusRepository statuses = mock(ExpeditionStatusRepository.class);
        UserRepository users = mock(UserRepository.class);
        LocationRepository locations = mock(LocationRepository.class);
        TripAccessService access = mock(TripAccessService.class);
        ExpeditionStatusService statusService = mock(ExpeditionStatusService.class);
        doThrow(new ResponseStatusException(HttpStatus.FORBIDDEN)).when(access).requireApprovedMember("pending@example.com", 6L);
        DashboardService dashboard = new DashboardService(trips, memberships, itineraries, statuses, users, locations, access, statusService);

        assertThrows(ResponseStatusException.class, () -> dashboard.getDashboard(6L, "pending@example.com"));
        verifyNoInteractions(users, statusService);
    }

    @Test
    void itineraryIsAvailableToAuthenticatedNonMember() {
        TripRepository trips = mock(TripRepository.class);
        ItineraryRepository itineraries = mock(ItineraryRepository.class);
        TripAccessService access = mock(TripAccessService.class);
        Trip trip = new Trip(); trip.setStatus(TripStatus.UPCOMING);
        when(trips.findById(7L)).thenReturn(Optional.of(trip));
//        TripController controller = new TripController(mock(TripService.class), trips, itineraries, access, mock(MemberService.class));
        ItineraryManagementService itineraryManagement =
                mock(ItineraryManagementService.class);

        TripController controller = new TripController(
                mock(TripService.class),
                trips,
                itineraries,
                access,
                mock(MemberService.class),
                itineraryManagement
        );
        var auth = new UsernamePasswordAuthenticationToken("reader@example.com", "n/a");

        assertEquals(List.of(), controller.itinerary(7L, auth));
        verifyNoInteractions(access);
    }

    @Test
    void completedTripRejectsLocationSharingAndSosWrites() {
        TripRepository trips = mock(TripRepository.class);
        TripAccessService access = mock(TripAccessService.class);
        Trip completed = new Trip(); completed.setStatus(TripStatus.COMPLETED);
        when(trips.findById(8L)).thenReturn(Optional.of(completed));
        SosRepository sos = mock(SosRepository.class);
        LocationService location = new LocationService(mock(LocationRepository.class), trips, mock(UserRepository.class),
                mock(TripMemberRepository.class), mock(SimpMessagingTemplate.class), sos, access);
        doNothing().when(access).requireApprovedMember("member@example.com", 8L);

        var error = assertThrows(ResponseStatusException.class, () -> location.startSharing("member@example.com", 8L));
        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        SosRequest request = new SosRequest(); request.setTripId(8L); request.setLatitude(30.0); request.setLongitude(78.0);
        var sosError = assertThrows(ResponseStatusException.class, () -> location.sendSOS(
                new UsernamePasswordAuthenticationToken("member@example.com", "n/a"), request));
        assertEquals(HttpStatus.CONFLICT, sosError.getStatusCode());
        verifyNoInteractions(sos);
    }
}
