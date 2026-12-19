package org.project.spiti_valley.auth.entity;

import jakarta.persistence.*;
import lombok.Getter;


@Entity
@Table(name="itinerary", indexes = {
        @Index(name = "idx_itinerary_parent_order", columnList = "itinerary_id, sort_order, day_number")
})
public class Itinerary {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    // Legacy trip association is retained for existing readers and records.
    @Column(name = "trip_id", nullable = true)
    private Long tripId;

    /**
     * When application code associates this day with a parent itinerary, it must also
     * set tripId to the ID of itinerary.getTrip(). No automatic synchronization is
     * performed because tripId remains a separately persisted legacy field.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "itinerary_id", foreignKey = @ForeignKey(name = "fk_itinerary_parent"))
    private TripItinerary itinerary;

    private int dayNumber;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    @Column(columnDefinition = "VARCHAR")
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(columnDefinition = "VARCHAR")
    private String location;

    @Column(length = 255)
    private String startingLocation;

    @Column(length = 255)
    private String destination;

    @Column(columnDefinition = "TEXT")
    private String activities;

    @Column(length = 255)
    private String overnightStay;

    @Column(columnDefinition = "VARCHAR")
    private String image;


    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setImage(String image) {
        this.image = image;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public void setTitle(String title) {
        this.title = title;
    }



    public Long getId() {
        return id;
    }

    public String getImage() {
        return image;
    }

    public String getLocation() {
        return location;
    }

    public String getTitle() {
        return title;
    }

    public Long getTripId() {
        return tripId;
    }

    public void setTripId(Long tripId) {
        Long parentTripId = itinerary == null || itinerary.getTrip() == null ? null : itinerary.getTrip().getId();
        if (parentTripId != null && !parentTripId.equals(tripId)) {
            throw new IllegalArgumentException("tripId must match the parent itinerary's trip");
        }
        this.tripId = tripId;
    }

    public int getDayNumber() {
        return dayNumber;
    }

    public void setDayNumber(int dayNumber) {
        this.dayNumber = dayNumber;
    }

    public TripItinerary getItinerary() { return itinerary; }
    public void setItinerary(TripItinerary itinerary) {
        validateParentTrip(itinerary);
        if (this.itinerary == itinerary) {
            synchronizeLegacyTripId(itinerary);
            return;
        }
        TripItinerary previous = this.itinerary;
        this.itinerary = itinerary;
        if (previous != null) previous.getDays().remove(this);
        if (itinerary != null && !itinerary.getDays().contains(this)) itinerary.getDays().add(this);
        synchronizeLegacyTripId(itinerary);
    }

    private void synchronizeLegacyTripId(TripItinerary parent) {
        if (parent == null || parent.getTrip() == null) return;
        Long parentTripId = parent.getTrip().getId();
        if (parentTripId == null) return;
        tripId = parentTripId;
    }

    private void validateParentTrip(TripItinerary parent) {
        if (parent == null || parent.getTrip() == null || parent.getTrip().getId() == null) return;
        if (tripId != null && !tripId.equals(parent.getTrip().getId())) {
            throw new IllegalArgumentException("parent itinerary belongs to a different trip than tripId");
        }
    }
    public Long getItineraryId() { return itinerary == null ? null : itinerary.getId(); }
    public int getSortOrder() { return sortOrder; }
    public void setSortOrder(int sortOrder) { this.sortOrder = sortOrder; }
    public String getStartingLocation() { return startingLocation; }
    public void setStartingLocation(String startingLocation) { this.startingLocation = startingLocation; }
    public String getDestination() { return destination; }
    public void setDestination(String destination) { this.destination = destination; }
    public String getActivities() { return activities; }
    public void setActivities(String activities) { this.activities = activities; }
    public String getOvernightStay() { return overnightStay; }
    public void setOvernightStay(String overnightStay) { this.overnightStay = overnightStay; }
}
