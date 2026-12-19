package org.project.spiti_valley.auth.DTO;

import org.project.spiti_valley.auth.entity.Trip;
import org.project.spiti_valley.auth.entity.TripStatus;
import java.time.LocalDate;

public record TripSummaryDTO(Long id, String title, String destination,
                             String description, LocalDate startDate,
                             LocalDate endDate, String coverImage,
                             TripStatus status) {
    public static TripSummaryDTO from(Trip trip) {
        return new TripSummaryDTO(trip.getId(), trip.getTitle(), trip.getDestination(),
                trip.getDescription(), trip.getStartDate(), trip.getEndDate(),
                trip.getCoverImage(), trip.getStatus());
    }
}
