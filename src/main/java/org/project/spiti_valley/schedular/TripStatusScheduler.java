package org.project.spiti_valley.schedular;

import lombok.RequiredArgsConstructor;
import org.project.spiti_valley.auth.service.TripStatusService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class TripStatusScheduler {
    private final TripStatusService tripStatusService;

    @Scheduled(cron = "0 0 0 * * *", zone = "${tripsync.application-time-zone:Asia/Kolkata}")
    public void synchronizeTripStatuses() {
        tripStatusService.synchronizeAll();
    }
}
