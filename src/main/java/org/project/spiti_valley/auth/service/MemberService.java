package org.project.spiti_valley.auth.service;


import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.project.spiti_valley.auth.DTO.MemberResponse;
import org.project.spiti_valley.auth.DTO.UpdateRoleRequest;
import org.project.spiti_valley.auth.entity.Traveller;
import org.project.spiti_valley.auth.entity.Trip;
import org.project.spiti_valley.auth.repository.TripMemberRepository;
import org.project.spiti_valley.auth.repository.TripRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class MemberService {

    private final TripRepository tripRepository;
    private final TripMemberRepository tripMemberRepository;

    public List<MemberResponse> getMembers(Long tripId) {

        // Since there is only one expedition
        Trip trip = tripRepository.findById(tripId).orElse(null);

        if (trip == null) {
            throw new RuntimeException("No expedition found.");
        }

        List<Traveller> members = tripMemberRepository.findByTrip(trip).stream()
                .filter(m -> m.getMembershipStatus() == org.project.spiti_valley.auth.entity.MembershipStatus.APPROVED).toList();

        List<MemberResponse> response = new ArrayList<>();

        for (Traveller member : members) {

            MemberResponse dto = new MemberResponse();

            dto.setId((long) member.getUser().getId());

            dto.setName(
                    member.getUser().getName()
            );

            dto.setProfilePicture(
                    member.getUser().getPfp()
            );

            dto.setRole(
                    member.getTripRole().toString()
            );

            dto.setOnline(
                    member.getOnline()
            );

            dto.setBatteryPercentage(
                    member.getBatteryPercentage()
            );

            dto.setCurrentSpeed(
                    member.getCurrentSpeed()
            );

            dto.setLastUpdated(
                    member.getLastUpdated()
            );

            response.add(dto);
        }

        return response;
    }
    @Transactional
    public void removeMember(int memberId) {

        Traveller member = tripMemberRepository.findById(memberId)
                .orElseThrow(() -> new RuntimeException("Member not found"));

        tripMemberRepository.delete(member);
    }
    @Transactional
    public void updateRole(Long memberId, UpdateRoleRequest request) {

        Traveller member = tripMemberRepository.findById(Math.toIntExact(memberId))
                .orElseThrow(() -> new RuntimeException("Member not found"));

        member.setTripRole(request.getRole());

        tripMemberRepository.save(member);
    }

}
