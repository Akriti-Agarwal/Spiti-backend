package org.project.spiti_valley.auth.DTO;

import org.project.spiti_valley.auth.entity.Traveller;
import org.project.spiti_valley.auth.entity.MembershipStatus;
import org.project.spiti_valley.auth.entity.TripRole;
import java.time.LocalDate;

public record MyTripRequestDTO(Long tripId, String title, String destination,
                               LocalDate startDate, LocalDate endDate, String coverImage,
                               MembershipStatus membershipStatus, TripRole tripRole) {
    public static MyTripRequestDTO from(Traveller m) {
        var t = m.getTrip();
        return new MyTripRequestDTO(t.getId(), t.getTitle(), t.getDestination(), t.getStartDate(),
                t.getEndDate(), t.getCoverImage(), m.getMembershipStatus(), m.getTripRole());
    }
}
