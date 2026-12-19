package org.project.spiti_valley.auth.controller;

import lombok.RequiredArgsConstructor;
import org.project.spiti_valley.auth.DTO.ExpeditionStatusResponseDTO;
import org.project.spiti_valley.auth.service.ExpeditionStatusService;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.Authentication;
import org.project.spiti_valley.auth.service.TripAccessService;

@RestController
@RequestMapping("/api/expedition")
@RequiredArgsConstructor
public class ExpeditionStatusController {

    private final ExpeditionStatusService expeditionStatusService;
    private final TripAccessService tripAccessService;

    @GetMapping("/{tripId}")
    public ExpeditionStatusResponseDTO getStatus(
            @PathVariable Long tripId, Authentication auth) {
        tripAccessService.requireApprovedMember(auth.getName(), tripId);
        return expeditionStatusService.getStatus(tripId);
    }
}
