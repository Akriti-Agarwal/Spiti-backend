package org.project.spiti_valley.auth.DTO;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

public record TripWriteRequest(@NotBlank String title, @NotBlank String destination,
        String description, @NotNull LocalDate startDate, @NotNull LocalDate endDate,
        String coverImage) {}
