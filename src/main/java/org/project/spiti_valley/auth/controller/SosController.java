package org.project.spiti_valley.auth.controller;

import lombok.RequiredArgsConstructor;
import org.project.spiti_valley.auth.DTO.SosRequest;
import org.project.spiti_valley.location.service.LocationService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/sos")
@RequiredArgsConstructor
public class SosController {

    private final LocationService sosService;

    @PostMapping
    public ResponseEntity<?> sendSOS(
            Authentication authentication,
            @RequestBody SosRequest request){

        sosService.sendSOS(authentication, request);

        return ResponseEntity.ok("SOS Sent");
    }

}