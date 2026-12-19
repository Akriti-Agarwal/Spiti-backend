package org.project.spiti_valley.auth.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "sos_alerts")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class SosAlert {
    public enum Status { ACTIVE, ACKNOWLEDGED, RESOLVED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    private User user;

    private Long tripId;

    private Double latitude;

    private Double longitude;

    private String locationName;

    private LocalDateTime createdAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status = Status.ACTIVE;
    @ManyToOne
    private User acknowledgedBy;
    private LocalDateTime acknowledgedAt;
    @ManyToOne
    private User resolvedBy;
    private LocalDateTime resolvedAt;
    @OneToMany(mappedBy = "alert", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("createdAt ASC")
    private List<SosStatusEvent> statusEvents = new ArrayList<>();
}
