package org.project.spiti_valley.auth.repository;

import org.project.spiti_valley.auth.entity.Traveller;
import org.project.spiti_valley.auth.entity.Trip;
import org.project.spiti_valley.auth.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import org.project.spiti_valley.auth.entity.MembershipStatus;
public interface TripMemberRepository
        extends JpaRepository<Traveller,Integer> {
    List<Traveller> findByTrip(Trip trip);
    List<Traveller> findByTripId(Long tripId);
    Optional<Traveller> findByUserAndTrip(User user, Trip trip);
    List<Traveller> findByUser(User user);
    int countByTripId(Long tripId);
    int countByTripIdAndMembershipStatus(Long tripId, MembershipStatus membershipStatus);
    List<Traveller> findByTripIdAndMembershipStatus(
            Long tripId,
            MembershipStatus membershipStatus
    );

    List<Traveller> findByUserAndMembershipStatus(
            User user,
            MembershipStatus membershipStatus
    );

    boolean existsByUserAndTrip(User user, Trip trip);
}
