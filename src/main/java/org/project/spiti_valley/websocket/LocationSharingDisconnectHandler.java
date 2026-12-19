package org.project.spiti_valley.websocket;

import lombok.RequiredArgsConstructor;
import org.project.spiti_valley.location.service.LocationService;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class LocationSharingDisconnectHandler {
    private final LocationService locationService;

    @EventListener
    public void onLocationSharingDisconnect(LocationSharingDisconnectedEvent event) {
        locationService.handleDisconnect(event.email(), event.tripId());
    }
}
