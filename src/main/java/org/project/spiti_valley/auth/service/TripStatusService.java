package org.project.spiti_valley.auth.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.project.spiti_valley.auth.entity.Trip;
import org.project.spiti_valley.auth.entity.TripStatus;
import org.project.spiti_valley.auth.repository.TripRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class TripStatusService {
    private final TripRepository tripRepository;
    private final Clock tripClock;

    public TripStatus calculateDateBasedStatus(Trip trip) {
        if (trip.getStartDate() == null || trip.getEndDate() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Trip start and end dates are required to calculate status");
        }
        if (trip.getEndDate().isBefore(trip.getStartDate())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Trip end date must be on or after its start date");
        }

        LocalDate today = LocalDate.now(tripClock);
        if (today.isBefore(trip.getStartDate())) return TripStatus.UPCOMING;
        if (today.isAfter(trip.getEndDate())) return TripStatus.COMPLETED;
        return TripStatus.ACTIVE;
    }

    /** Synchronizes a date-driven trip while preserving manual deactivation. */
    public boolean synchronize(Trip trip) {
        if (trip.getStatus() == TripStatus.INACTIVE) return false;
        TripStatus calculated = calculateDateBasedStatus(trip);
        if (trip.getStatus() == calculated) return false;
        trip.setStatus(calculated);
        return true;
    }

    @Transactional
    public int synchronizeAll() {
        List<Trip> changed = new ArrayList<>();
        for (Trip trip : tripRepository.findAllEligibleForStatusSync(TripStatus.INACTIVE)) {
            try {
                if (synchronize(trip)) changed.add(trip);
            } catch (ResponseStatusException invalidDates) {
                log.warn("Skipping status synchronization for trip {} because its dates are invalid", trip.getId());
            }
        }
        if (!changed.isEmpty()) tripRepository.saveAll(changed);
        return changed.size();
    }

    public void reactivate(Trip trip) {
        trip.setStatus(calculateDateBasedStatus(trip));
    }
}
