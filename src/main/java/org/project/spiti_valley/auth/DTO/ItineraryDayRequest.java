package org.project.spiti_valley.auth.DTO;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ItineraryDayRequest(
        @NotNull @Min(1) Integer dayNumber,
        @Size(max = 255) String title,
        String description,
        @Size(max = 255) String location,
        String image,
        @Size(max = 255) String startingLocation,
        @Size(max = 255) String destination,
        String activities,
        @Size(max = 255) String overnightStay) {}
