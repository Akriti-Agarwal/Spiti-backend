package org.project.spiti_valley.auth.service;

import lombok.RequiredArgsConstructor;
import org.project.spiti_valley.auth.DTO.ExpeditionStatusResponseDTO;
import org.project.spiti_valley.auth.entity.ExpeditionStatus;
import org.project.spiti_valley.auth.repository.ExpeditionStatusRepository;
import org.project.spiti_valley.auth.repository.TripRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class ExpeditionStatusService {

    private final ExpeditionStatusRepository expeditionStatusRepository;
    private final TripRepository tripRepository;

    public ExpeditionStatusResponseDTO getStatus(Long tripId) {
        ExpeditionStatus status = getOrInitialize(tripId);

        return new ExpeditionStatusResponseDTO(
                status.getId(),
                status.getCurrentDay(),
                status.isCompleted()
        );
    }

    @Transactional
    public ExpeditionStatus getOrInitialize(Long tripId) {
        var trip = tripRepository.findById(tripId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Trip not found"));
        ExpeditionStatus status = expeditionStatusRepository.findByTrip_Id(tripId);
        if (status != null) return status;
        status = new ExpeditionStatus();
        status.setTrip(trip);
        status.setCurrentDay(1);
        status.setProgress(0);
        status.setCompleted(false);
        status.setUpdatedAt(java.time.LocalDateTime.now());
        return expeditionStatusRepository.save(status);
    }
}
