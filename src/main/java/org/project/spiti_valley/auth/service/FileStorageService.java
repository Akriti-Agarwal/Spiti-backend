
package org.project.spiti_valley.auth.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.*;
import java.util.UUID;

@Service
public class FileStorageService {

    @Value("${BACKEND_URL:http://localhost:8080}")
    private String backendUrl;

    private final Path uploadDirectory = Paths.get("uploads");

    public String saveFile(MultipartFile file) throws IOException {

        // Create uploads folder if it doesn't exist
        if (!Files.exists(uploadDirectory)) {
            Files.createDirectories(uploadDirectory);
        }

        // Get original filename
        String originalFileName = file.getOriginalFilename();

        if (originalFileName == null || originalFileName.isEmpty()) {
            throw new RuntimeException("Invalid file name");
        }

        // Generate unique filename
        String fileName =
                UUID.randomUUID()
                        + "_"
                        + originalFileName;

        // Save file
        Files.copy(
                file.getInputStream(),
                uploadDirectory.resolve(fileName),
                StandardCopyOption.REPLACE_EXISTING
        );

        // Return URL
        return backendUrl + "/uploads/" + fileName;
    }
}
