package org.project.spiti_valley.auth.DTO;

import org.project.spiti_valley.auth.entity.Itinerary;

public record ItineraryDayDTO(Long id, Long tripId, Long itineraryId, int dayNumber,
        int sortOrder, String title, String description, String location, String image,
        String startingLocation, String destination, String activities, String overnightStay) {
    public static ItineraryDayDTO from(Itinerary day) {
        return new ItineraryDayDTO(day.getId(), day.getTripId(), day.getItineraryId(), day.getDayNumber(),
                day.getSortOrder(), day.getTitle(), day.getDescription(), day.getLocation(), day.getImage(),
                day.getStartingLocation(), day.getDestination(), day.getActivities(), day.getOvernightStay());
    }
}
