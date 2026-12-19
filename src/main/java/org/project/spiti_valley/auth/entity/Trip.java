package org.project.spiti_valley.auth.entity;

import jakarta.persistence.*;
import org.project.spiti_valley.location.entity.LocationUpdate;

import java.time.LocalDate;
import java.util.List;

@Entity
@Table(name="trip")
public class Trip {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    String title;
    String destination;
    LocalDate startDate;
    LocalDate endDate;
    String description;
    String coverImage;
    @OneToMany(mappedBy = "trip")
    private List<LocationUpdate> locations;
    @OneToOne(mappedBy = "trip", fetch = FetchType.LAZY)
    private TripItinerary itinerary;
    @Enumerated(EnumType.STRING)
    private TripStatus status;



    public String getCoverImage() {
        return coverImage;
    }

    public void setCoverImage(String coverImage) {
        this.coverImage = coverImage;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public TripStatus getStatus() {
        return status;
    }

    public void setStatus(TripStatus status) {
        this.status = status;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public TripItinerary getItinerary() { return itinerary; }

    public void setItinerary(TripItinerary itinerary) {
        if (this.itinerary == itinerary) return;
        TripItinerary previous = this.itinerary;
        this.itinerary = itinerary;
        if (previous != null && previous.getTrip() == this) previous.setTrip(null);
        if (itinerary != null && itinerary.getTrip() != this) itinerary.setTrip(this);
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDate endDate) {
        this.endDate = endDate;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getDestination() {
        return destination;
    }

    public void setDestination(String destination) {
        this.destination = destination;
    }
}
