package org.project.spiti_valley.auth.controller;

import lombok.RequiredArgsConstructor;
import org.project.spiti_valley.auth.DTO.UserProfileDTO;
import org.project.spiti_valley.auth.entity.User;
import org.project.spiti_valley.auth.service.DashboardService;
import org.project.spiti_valley.auth.service.ProfileService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

@RestController
@RequestMapping("/api/profile")
@RequiredArgsConstructor
public class ProfileController {

    private final ProfileService profileService;
    private final DashboardService dashboardService;

    @PostMapping("/upload-pfp")
    public ResponseEntity<?> uploadProfilePicture(
            @RequestParam("file") MultipartFile file,
            Authentication authentication) {
        String email = authentication.getName();

        try {

            String imageUrl = profileService.uploadProfilePicture(
                    file,
                    authentication.getName()
            );

            return ResponseEntity.ok(
                    Map.of(
                            "pfp", imageUrl
                    )
            );

        } catch (Exception e) {

            return ResponseEntity
                    .badRequest()
                    .body(Map.of("error", e.getMessage()));

        }
    }

    @GetMapping("/me")
    public ResponseEntity<UserProfileDTO> getCurrentUser(Authentication authentication) {

        String email = authentication.getName();
        UserProfileDTO user = profileService.getCurrentUser(email);

        return ResponseEntity.ok(
                new UserProfileDTO(
                        user.getName(),
                        user.getEmail(),
                        user.getPhoneNumber(),
                        user.getPfp()

                )
        );
    }
}