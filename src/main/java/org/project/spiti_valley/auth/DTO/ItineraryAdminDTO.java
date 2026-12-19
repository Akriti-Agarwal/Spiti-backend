package org.project.spiti_valley.auth.DTO;

import org.project.spiti_valley.auth.entity.TripItinerary;
import org.project.spiti_valley.auth.entity.ItineraryPublicationStatus;
import java.time.LocalDateTime;
import java.util.List;

public record ItineraryAdminDTO(Long id, Long tripId, ItineraryPublicationStatus publicationStatus,
        LocalDateTime createdAt, LocalDateTime updatedAt, LocalDateTime publishedAt,
        List<ItineraryDayDTO> days) {
    public static ItineraryAdminDTO from(TripItinerary parent, List<ItineraryDayDTO> days) {
        return new ItineraryAdminDTO(parent.getId(), parent.getTripId(), parent.getPublicationStatus(),
                parent.getCreatedAt(), parent.getUpdatedAt(), parent.getPublishedAt(), days);
    }
}
