
package org.project.spiti_valley.auth.service;

import lombok.RequiredArgsConstructor;
import org.project.spiti_valley.auth.DTO.UserProfileDTO;
import org.project.spiti_valley.auth.entity.User;
import org.project.spiti_valley.auth.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ProfileService {

    private final UserRepository userRepository;

    @Value("${BACKEND_URL:http://localhost:8080}")
    private String backendUrl;

    @Value("${tripsync.profile.upload.directory:uploads}")
    private String uploadDirectory;

    public String uploadProfilePicture(
            MultipartFile file,
            String email
    ) throws IOException {

        if (file.isEmpty()) {
            throw new RuntimeException("File is empty");
        }
        if (file.getSize() > 5 * 1024 * 1024) throw new IllegalArgumentException("Profile image must be 5 MB or smaller");
        String contentType = file.getContentType();
        String extension = switch (contentType == null ? "" : contentType) {
            case "image/jpeg" -> ".jpg";
            case "image/png" -> ".png";
            case "image/webp" -> ".webp";
            default -> throw new IllegalArgumentException("Only JPEG, PNG, and WebP images are allowed");
        };

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new RuntimeException("User not found")
                );

        String fileName = UUID.randomUUID() + extension;

        Path uploadPath = Paths.get(uploadDirectory);

        if (!Files.exists(uploadPath)) {
            Files.createDirectories(uploadPath);
        }

        Files.copy(
                file.getInputStream(),
                uploadPath.resolve(fileName),
                StandardCopyOption.REPLACE_EXISTING
        );

        String imageUrl = backendUrl + "/uploads/" + fileName;

        user.setPfp(imageUrl);

        userRepository.save(user);

        return imageUrl;
    }

    public UserProfileDTO getCurrentUser(String email) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        return new UserProfileDTO(
                user.getName(),
                user.getEmail(),
                user.getPhoneNumber(),
                user.getPfp()
        );
    }
}
