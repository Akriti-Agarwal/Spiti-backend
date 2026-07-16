package org.project.spiti_valley.auth.controller;


import lombok.RequiredArgsConstructor;
import org.project.spiti_valley.auth.DTO.DashboardResponseDTO;
import org.project.spiti_valley.auth.service.DashboardService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;


@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
public class DashboardController {


    private final DashboardService dashboardService;
    @GetMapping
    public DashboardResponseDTO getDashboard(

            Authentication authentication) {

        String email = authentication.getName();


        return dashboardService.getDashboard( email);
    }


}