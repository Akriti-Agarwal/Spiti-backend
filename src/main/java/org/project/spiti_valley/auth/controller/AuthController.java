package org.project.spiti_valley.auth.controller;

import jakarta.persistence.criteria.Path;
import lombok.RequiredArgsConstructor;
import org.project.spiti_valley.auth.DTO.*;
import org.project.spiti_valley.auth.entity.User;
import org.project.spiti_valley.auth.repository.UserRepository;
import org.project.spiti_valley.auth.service.AuthService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@CrossOrigin(origins = "http://localhost:5173")
public class AuthController {
    private final AuthService authService;
    private final UserRepository userRepository;
    @PostMapping("/login")
    public ResponseEntity<LoginResponseDTO> login(@RequestBody LoginRequestDTO loginRequestDTO) {
        return ResponseEntity.ok(authService.login(loginRequestDTO));
    }
    @PostMapping("/register")
    public ResponseEntity<RegisterResponseDTO> register(
            @RequestBody RegisterRequestDTO request) {

        RegisterResponseDTO response = authService.register(request);
        return ResponseEntity.ok(response);
    }
    @GetMapping("/get")
    public  ResponseEntity<List<RegisterResponseDTO>> getAllTravellers()
    {
        System.out.println("Inside GET Controller");
        List<RegisterResponseDTO> registerResponseDTOList = authService.getAllTravellers();
        return ResponseEntity.ok(registerResponseDTOList);
    }
    @PutMapping("/me")
    public ResponseEntity<UpdateProfileResponseDTO> updateProfile(
            Authentication authentication,
            @RequestBody UpdateProfileRequestDTO request) {

        String email = authentication.getName();

        return ResponseEntity.ok(
                authService.updateProfile(email, request)
        );
    }
    @PutMapping("/change-password")
    public ResponseEntity<String> changePassword(
            Authentication authentication,
            @RequestBody ChangePasswordRequestDTO request) {

        authService.changePassword(authentication.getName(), request);

        return ResponseEntity.ok("Password changed successfully");
    }


    }

