package org.project.spiti_valley.auth.controller;

import lombok.RequiredArgsConstructor;
import org.project.spiti_valley.auth.DTO.MemberResponse;
import org.project.spiti_valley.auth.DTO.UpdateRoleRequest;
import org.project.spiti_valley.auth.service.MemberService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/members")
@RequiredArgsConstructor
public class MemberController {

    private final MemberService memberService;

    @GetMapping
    public ResponseEntity<List<MemberResponse>> getMembers() {
        System.out.println("===== Member API Called =====");

        return ResponseEntity.ok(
                memberService.getMembers()
        );
    }
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<?> removeMember(@PathVariable Long id) {

        memberService.removeMember(Math.toIntExact(id));

        return ResponseEntity.ok("Member removed successfully");
    }
    @PutMapping("/{id}/role")
    public ResponseEntity<String> updateRole(
            @PathVariable Long id,
            @RequestBody UpdateRoleRequest request) {

        memberService.updateRole(id, request);

        return ResponseEntity.ok("Role updated successfully");
    }
}
