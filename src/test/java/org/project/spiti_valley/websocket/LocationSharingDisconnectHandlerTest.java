package org.project.spiti_valley.websocket;

import org.junit.jupiter.api.Test;
import org.project.spiti_valley.location.service.LocationService;

import static org.mockito.Mockito.*;

class LocationSharingDisconnectHandlerTest {
    @Test
    void disconnectMarksThatUsersTripSharingOffline() {
        LocationService service = mock(LocationService.class);
        LocationSharingDisconnectHandler handler = new LocationSharingDisconnectHandler(service);
        handler.onLocationSharingDisconnect(new LocationSharingDisconnectedEvent("traveller@example.com", 11L));
        verify(service).handleDisconnect("traveller@example.com", 11L);
    }
}
