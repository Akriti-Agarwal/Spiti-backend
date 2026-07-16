package org.project.spiti_valley.schedular;

import lombok.RequiredArgsConstructor;
import org.project.spiti_valley.auth.entity.ExpeditionStatus;
import org.project.spiti_valley.auth.entity.Trip;
import org.project.spiti_valley.auth.entity.TripStatus;
import org.project.spiti_valley.auth.repository.ExpeditionStatusRepository;
import org.project.spiti_valley.auth.repository.TripRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

@Component
@RequiredArgsConstructor
public class ExpeditionSchedular {
    private final TripRepository tripRepository;
    private final ExpeditionStatusRepository expeditionStatusRepository;
    @Scheduled(cron = "0 0 0 * * *")
    public void updateExpeditionStatus(){
        Trip trip = tripRepository.findByStatus(TripStatus.ACTIVE);

        if(trip == null){
            return;
        }
        LocalDate today = LocalDate.now();


        long days =
                ChronoUnit.DAYS.between(
                        trip.getStartDate(),
                        today
                );
        int currentDay = (int)days + 1;
        if(currentDay < 1){
            currentDay = 1;
        }
       else if(currentDay > 7){
            currentDay = 7;
        }
        ExpeditionStatus status =
                expeditionStatusRepository.findByTrip_Id(
                        trip.getId()
                );
        if(status == null){
            status = new ExpeditionStatus();
            status.setTrip(trip);
            status.setCompleted(false);

        }
        int progress = (currentDay * 100) / 7;

        status.setProgress(progress);
        status.setUpdatedAt(LocalDateTime.now());
        status.setCurrentDay(currentDay);
        status.setUpdatedAt(
                LocalDateTime.now()
        );

        status.setCompleted(
                today.isAfter(
                        trip.getEndDate()
                )
        );

        expeditionStatusRepository.save(status);
    }
}
