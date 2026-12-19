package org.project.spiti_valley.auth.DTO;

import org.project.spiti_valley.auth.entity.Traveller;
import org.project.spiti_valley.auth.entity.MembershipStatus;
import org.project.spiti_valley.auth.entity.TripRole;

import java.time.LocalDateTime;

public record MembershipResponse(
        Integer membershipId,
        Integer userId,
        String name,
        String email,
        Long tripId,
        TripRole tripRole,
        MembershipStatus membershipStatus,
        LocalDateTime joinedAt
) {
    public static MembershipResponse from(Traveller traveller) {

        return new MembershipResponse(
                traveller.getId(),
                traveller.getUser().getId(),
                traveller.getUser().getName(),
                traveller.getUser().getEmail(),
                traveller.getTrip().getId(),
                traveller.getTripRole(),
                traveller.getMembershipStatus(),
                traveller.getJoined_at()
        );
    }
}
