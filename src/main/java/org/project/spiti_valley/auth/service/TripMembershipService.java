
package org.project.spiti_valley.auth.service;

import lombok.RequiredArgsConstructor;
import org.project.spiti_valley.auth.DTO.MembershipResponse;
import org.project.spiti_valley.auth.entity.*;
import org.project.spiti_valley.auth.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class TripMembershipService {

    private final TripMemberRepository tripMemberRepository;
    private final TripRepository tripRepository;
    private final UserRepository userRepository;

    // User requests to join a trip
    @Transactional
    public MembershipResponse requestToJoin(Long tripId, String email) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        Trip trip = tripRepository.findById(tripId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Trip not found"));

        var existing = tripMemberRepository.findByUserAndTrip(user, trip);

        if (existing.isPresent()) {

            Traveller membership = existing.get();

            if (membership.getMembershipStatus() == MembershipStatus.PENDING) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Join request is already pending");
            }

            if (membership.getMembershipStatus() == MembershipStatus.APPROVED) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "You are already a member of this trip");
            }

            // Allow previously rejected users to request again
            membership.setMembershipStatus(MembershipStatus.PENDING);
            membership.setJoined_at(null);

            return MembershipResponse.from(
                    tripMemberRepository.save(membership));
        }

        Traveller membership = new Traveller();
        membership.setUser(user);
        membership.setTrip(trip);
        membership.setTripRole(TripRole.TRAVELLER);
        membership.setMembershipStatus(MembershipStatus.PENDING);

        return MembershipResponse.from(
                tripMemberRepository.save(membership));
    }

    @Transactional(readOnly = true)
    public List<org.project.spiti_valley.auth.DTO.MyTripRequestDTO> myRequests(String email) {
        User user = userRepository.findByEmail(email).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        return tripMemberRepository.findByUser(user).stream().map(org.project.spiti_valley.auth.DTO.MyTripRequestDTO::from).toList();
    }

    @Transactional(readOnly = true)
    public MembershipResponse membership(Long tripId, String email) {
        User user = userRepository.findByEmail(email).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        Trip trip = tripRepository.findById(tripId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Trip not found"));
        return tripMemberRepository.findByUserAndTrip(user, trip).map(MembershipResponse::from)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No membership request for this trip"));
    }

    // Admin views pending requests
    @Transactional(readOnly = true)
    public List<MembershipResponse> getPendingRequests(
            Long tripId, String adminEmail) {

        tripRepository.findById(tripId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Trip not found"));

        verifyTripAdmin(tripId, adminEmail);

        return tripMemberRepository
                .findByTripIdAndMembershipStatus(
                        tripId, MembershipStatus.PENDING)
                .stream()
                .map(MembershipResponse::from)
                .toList();
    }

    // Approve a pending membership request
    @Transactional
    public MembershipResponse approveRequest(
            Integer membershipId, String adminEmail) {

        Traveller membership = getPendingRequest(membershipId);

        verifyTripAdmin(membership.getTrip().getId(), adminEmail);

        membership.setMembershipStatus(MembershipStatus.APPROVED);
        membership.setJoined_at(LocalDateTime.now());

        return MembershipResponse.from(
                tripMemberRepository.save(membership));
    }

    // Reject a pending membership request
    @Transactional
    public MembershipResponse rejectRequest(
            Integer membershipId, String adminEmail) {

        Traveller membership = getPendingRequest(membershipId);

        verifyTripAdmin(membership.getTrip().getId(), adminEmail);

        membership.setMembershipStatus(MembershipStatus.REJECTED);

        return MembershipResponse.from(
                tripMemberRepository.save(membership));
    }

    private Traveller getPendingRequest(Integer membershipId) {

        Traveller membership = tripMemberRepository.findById(membershipId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Membership request not found"));

        if (membership.getMembershipStatus() != MembershipStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This request is not pending");
        }

        return membership;
    }

    // Verify Platform Admin or assigned Trip Admin
    private void verifyTripAdmin(Long tripId, String adminEmail) {

        User user = userRepository.findByEmail(adminEmail)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        if (user.getGlobalRole() == GlobalRole.PLATFORM_ADMIN) {
            return;
        }

        Trip trip = tripRepository.findById(tripId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Trip not found"));

        Traveller adminMembership = tripMemberRepository
                .findByUserAndTrip(user, trip)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "You are not an admin of this trip"));

        if (adminMembership.getMembershipStatus() != MembershipStatus.APPROVED
                || adminMembership.getTripRole() != TripRole.ADMIN) {

            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You are not authorized to manage this trip");
        }
    }
}
