package org.project.spiti_valley.auth.service;

import lombok.RequiredArgsConstructor;
import org.project.spiti_valley.auth.DTO.ExpeditionStatusResponseDTO;
import org.project.spiti_valley.auth.entity.ExpeditionStatus;
import org.project.spiti_valley.auth.repository.ExpeditionStatusRepository;
import org.project.spiti_valley.auth.repository.ItineraryRepository;
import org.project.spiti_valley.auth.repository.TripRepository;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ExpeditionStatusService {

    private final ExpeditionStatusRepository expeditionStatusRepository;
    private final TripRepository tripRepository;
    private final ItineraryRepository itineraryRepository;

    public ExpeditionStatusResponseDTO getStatus(Long tripId) {

        ExpeditionStatus status =
                expeditionStatusRepository.findByTrip_Id(tripId);

        if (status == null) {
            throw new RuntimeException("Expedition status not found");
        }

        return new ExpeditionStatusResponseDTO(
                status.getId(),
                status.getCurrentDay(),
                status.isCompleted()
        );
    }
}