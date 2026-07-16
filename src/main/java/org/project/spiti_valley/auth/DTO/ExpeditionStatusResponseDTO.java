package org.project.spiti_valley.auth.DTO;

public class ExpeditionStatusResponseDTO {

    private Long tripId;
    private int currentDay;
    private boolean completed;

    public ExpeditionStatusResponseDTO() {
    }

    public ExpeditionStatusResponseDTO(Long tripId, int currentDay, boolean completed) {
        this.tripId = tripId;
        this.currentDay = currentDay;
        this.completed = completed;
    }

    public Long getTripId() {
        return tripId;
    }

    public void setTripId(Long tripId) {
        this.tripId = tripId;
    }

    public int getCurrentDay() {
        return currentDay;
    }

    public void setCurrentDay(int currentDay) {
        this.currentDay = currentDay;
    }

    public boolean isCompleted() {
        return completed;
    }

    public void setCompleted(boolean completed) {
        this.completed = completed;
    }
}