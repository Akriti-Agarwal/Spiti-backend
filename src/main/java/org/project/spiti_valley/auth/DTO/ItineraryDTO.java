package org.project.spiti_valley.auth.DTO;

import org.project.spiti_valley.auth.entity.Itinerary;

public record ItineraryDTO(Long id, Long tripId, int dayNumber, String title,
                           String description, String location, String image) {
    public static ItineraryDTO from(Itinerary item) {
        return new ItineraryDTO(item.getId(), item.getTripId(), item.getDayNumber(),
                item.getTitle(), item.getDescription(), item.getLocation(), item.getImage());
    }
}
