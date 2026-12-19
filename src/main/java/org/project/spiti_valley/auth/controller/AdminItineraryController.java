package org.project.spiti_valley.auth.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.project.spiti_valley.auth.DTO.*;
import org.project.spiti_valley.auth.service.ItineraryManagementService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/admin/trips/{tripId}/itinerary")
@RequiredArgsConstructor
public class AdminItineraryController {
    private final ItineraryManagementService itinerary;

    @GetMapping
    public ItineraryAdminDTO get(@PathVariable Long tripId) { return itinerary.get(tripId); }

    @PostMapping("/days")
    @ResponseStatus(HttpStatus.CREATED)
    public ItineraryDayDTO create(@PathVariable Long tripId, @Valid @RequestBody ItineraryDayRequest request) {
        return itinerary.create(tripId, request);
    }

    @PutMapping("/days/{dayId}")
    public ItineraryDayDTO update(@PathVariable Long tripId, @PathVariable Long dayId,
                                  @Valid @RequestBody ItineraryDayRequest request) {
        return itinerary.update(tripId, dayId, request);
    }

    @DeleteMapping("/days/{dayId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long tripId, @PathVariable Long dayId) { itinerary.delete(tripId, dayId); }

    @PutMapping("/reorder")
    public ItineraryAdminDTO reorder(@PathVariable Long tripId, @RequestBody List<Long> orderedDayIds) {
        return itinerary.reorder(tripId, orderedDayIds);
    }

    @PatchMapping("/publish")
    public ItineraryAdminDTO publish(@PathVariable Long tripId) { return itinerary.publish(tripId); }

    @PatchMapping("/unpublish")
    public ItineraryAdminDTO unpublish(@PathVariable Long tripId) { return itinerary.unpublish(tripId); }
}
