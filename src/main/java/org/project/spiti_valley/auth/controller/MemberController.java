package org.project.spiti_valley.auth.controller;

import lombok.RequiredArgsConstructor;
import org.project.spiti_valley.auth.DTO.MemberResponse;
import org.project.spiti_valley.auth.DTO.UpdateRoleRequest;
import org.project.spiti_valley.auth.service.MemberService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.project.spiti_valley.auth.service.TripAccessService;
import org.project.spiti_valley.auth.repository.TripMemberRepository;
import org.project.spiti_valley.auth.entity.TripRole;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/members")
@RequiredArgsConstructor
public class MemberController {

    private final MemberService memberService;
    private final TripAccessService tripAccessService;
    private final TripMemberRepository memberships;

    @GetMapping
    public ResponseEntity<List<MemberResponse>> getMembers(@RequestParam Long tripId, Authentication auth) {
        tripAccessService.requireApprovedMember(auth.getName(), tripId);
        return ResponseEntity.ok(
                memberService.getMembers(tripId)
        );
    }
    @DeleteMapping("/{id}")
    public ResponseEntity<?> removeMember(@PathVariable Long id, Authentication auth) {
        var membership = memberships.findById(Math.toIntExact(id)).orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND, "Membership not found"));
        tripAccessService.requireTripAdmin(auth.getName(), membership.getTrip().getId());
        memberService.removeMember(Math.toIntExact(id));

        return ResponseEntity.ok("Member removed successfully");
    }
    @PutMapping("/{id}/role")
    public ResponseEntity<String> updateRole(
            @PathVariable Long id,
            @RequestBody UpdateRoleRequest request, Authentication auth) {
        var membership = memberships.findById(Math.toIntExact(id)).orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND, "Membership not found"));
        tripAccessService.requireTripAdmin(auth.getName(), membership.getTrip().getId());
        if (request.getRole() == TripRole.ADMIN && !tripAccessService.isPlatformAdmin(tripAccessService.user(auth.getName()))) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.FORBIDDEN, "Only Platform Admins can assign Trip Admins");
        }
        memberService.updateRole(id, request);

        return ResponseEntity.ok("Role updated successfully");
    }
}
