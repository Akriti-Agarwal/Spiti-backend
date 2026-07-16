package org.project.spiti_valley.auth.controller;

import lombok.RequiredArgsConstructor;
import org.project.spiti_valley.auth.DTO.ExpeditionStatusResponseDTO;
import org.project.spiti_valley.auth.service.ExpeditionStatusService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/expedition")
@RequiredArgsConstructor
public class ExpeditionStatusController {

    private final ExpeditionStatusService expeditionStatusService;

    @GetMapping("/{tripId}")
    public ExpeditionStatusResponseDTO getStatus(
            @PathVariable Long tripId) {

        return expeditionStatusService.getStatus(tripId);
    }
}