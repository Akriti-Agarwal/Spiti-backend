package org.project.spiti_valley.auth.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "trip_itinerary", uniqueConstraints = {
        @UniqueConstraint(name = "uk_trip_itinerary_trip_id", columnNames = "trip_id")
})
public class TripItinerary {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "trip_id", nullable = false, unique = true,
            foreignKey = @ForeignKey(name = "fk_trip_itinerary_trip"))
    private Trip trip;

    @Enumerated(EnumType.STRING)
    @Column(name = "publication_status", nullable = false, length = 16)
    private ItineraryPublicationStatus publicationStatus = ItineraryPublicationStatus.DRAFT;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Column(name = "published_at")
    private LocalDateTime publishedAt;

    @OneToMany(mappedBy = "itinerary", fetch = FetchType.LAZY)
    @OrderBy("sortOrder ASC, dayNumber ASC")
    private List<Itinerary> days = new ArrayList<>();

    @PrePersist
    void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        if (createdAt == null) createdAt = now;
        if (updatedAt == null) updatedAt = now;
    }

    @PreUpdate
    void onUpdate() { updatedAt = LocalDateTime.now(); }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Trip getTrip() { return trip; }
    public void setTrip(Trip trip) {
        if (this.trip == trip) return;
        Trip previous = this.trip;
        this.trip = trip;
        if (previous != null && previous.getItinerary() == this) previous.setItinerary(null);
        if (trip != null && trip.getItinerary() != this) trip.setItinerary(this);
    }
    public Long getTripId() { return trip == null ? null : trip.getId(); }
    public ItineraryPublicationStatus getPublicationStatus() { return publicationStatus; }
    public void setPublicationStatus(ItineraryPublicationStatus publicationStatus) { this.publicationStatus = publicationStatus; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    public LocalDateTime getPublishedAt() { return publishedAt; }
    public void setPublishedAt(LocalDateTime publishedAt) { this.publishedAt = publishedAt; }
    public List<Itinerary> getDays() { return days; }

    public void addDay(Itinerary day) {
        if (day == null) throw new IllegalArgumentException("day must not be null");
        day.setItinerary(this);
    }

    public void removeDay(Itinerary day) {
        if (day != null && day.getItinerary() == this) day.setItinerary(null);
    }
}
