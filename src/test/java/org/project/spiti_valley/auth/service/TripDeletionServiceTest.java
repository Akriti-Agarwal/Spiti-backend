package org.project.spiti_valley.auth.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.project.spiti_valley.auth.entity.*;
import org.project.spiti_valley.auth.repository.*;
import org.project.spiti_valley.location.repository.LocationArchiveRepository;
import org.project.spiti_valley.location.repository.LocationRepository;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TripDeletionServiceTest {
    @Mock TripRepository trips;
    @Mock TripMemberRepository members;
    @Mock ExpeditionStatusRepository statuses;
    @Mock SosRepository sosAlerts;
    @Mock LocationRepository locations;
    @Mock LocationArchiveRepository archivedLocations;
    @Mock TripItineraryRepository parents;
    @Mock ItineraryRepository days;
    @InjectMocks TripDeletionService service;

    @Test
    void deletesUnusedTripAndItsOwnedParentAndDaysOnly() {
        Trip trip = trip(10L);
        TripItinerary parent = new TripItinerary(); parent.setId(50L); parent.setTrip(trip);
        Itinerary day = new Itinerary(); day.setId(70L); day.setTripId(10L); day.setItinerary(parent);
        when(trips.findById(10L)).thenReturn(Optional.of(trip));
        when(members.countByTripId(10L)).thenReturn(0);
        when(locations.existsByTrip_Id(10L)).thenReturn(false);
        when(archivedLocations.existsByTrip_Id(10L)).thenReturn(false);
        when(sosAlerts.existsByTripId(10L)).thenReturn(false);
        when(statuses.findByTrip_Id(10L)).thenReturn(unusedStatus(trip));
        when(parents.findByTrip_Id(10L)).thenReturn(Optional.of(parent));
        when(days.findByTripId(10L)).thenReturn(List.of(day));
        when(days.findByItinerary_IdOrderBySortOrderAscDayNumberAsc(50L)).thenReturn(List.of(day));

        service.delete(10L);

        verify(days).deleteAll(List.of(day));
        verify(parents).delete(parent);
        verify(statuses).delete(any(ExpeditionStatus.class));
        verify(trips).delete(trip);
        verify(trips, never()).delete(argThat(other -> other.getId() != 10L));
    }

    @Test
    void missingTripReturns404AndDeletesNothing() {
        when(trips.findById(11L)).thenReturn(Optional.empty());
        ResponseStatusException error = assertThrows(ResponseStatusException.class, () -> service.delete(11L));
        assertEquals(404, error.getStatusCode().value());
        verify(trips, never()).delete(any());
    }

    @Test
    void membershipHistoryBlocksDeletion() {
        when(trips.findById(12L)).thenReturn(Optional.of(trip(12L)));
        when(members.countByTripId(12L)).thenReturn(1);
        ResponseStatusException error = assertThrows(ResponseStatusException.class, () -> service.delete(12L));
        assertEquals(409, error.getStatusCode().value());
        assertTrue(error.getReason().contains("memberships or join requests"));
        verify(trips, never()).delete(any());
    }

    @Test
    void sosHistoryBlocksDeletion() {
        when(trips.findById(13L)).thenReturn(Optional.of(trip(13L)));
        when(members.countByTripId(13L)).thenReturn(0);
        when(locations.existsByTrip_Id(13L)).thenReturn(false);
        when(archivedLocations.existsByTrip_Id(13L)).thenReturn(false);
        when(sosAlerts.existsByTripId(13L)).thenReturn(true);
        ResponseStatusException error = assertThrows(ResponseStatusException.class, () -> service.delete(13L));
        assertEquals(409, error.getStatusCode().value());
        verify(trips, never()).delete(any());
    }

    private Trip trip(long id) { Trip trip = new Trip(); trip.setId(id); return trip; }
    private ExpeditionStatus unusedStatus(Trip trip) {
        ExpeditionStatus status = new ExpeditionStatus();
        status.setTrip(trip); status.setProgress(0); status.setCurrentDay(1); status.setCompleted(false);
        return status;
    }
}
