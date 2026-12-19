package org.project.spiti_valley.auth.controller;
import org.springframework.web.bind.annotation.PathVariable;

import lombok.RequiredArgsConstructor;
import org.project.spiti_valley.auth.DTO.SosRequest;
import org.project.spiti_valley.location.service.LocationService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.project.spiti_valley.auth.repository.SosRepository;
import org.project.spiti_valley.auth.repository.UserRepository;
import org.project.spiti_valley.auth.service.TripAccessService;
import org.project.spiti_valley.auth.entity.SosAlert;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.project.spiti_valley.auth.entity.SosStatusEvent;
import org.project.spiti_valley.auth.repository.SosStatusEventRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.transaction.annotation.Transactional;

@RestController
@RequestMapping("/api/sos")
@RequiredArgsConstructor
public class SosController {

    private final LocationService sosService;
    private final SosRepository alerts;
    private final TripAccessService access;
    private final UserRepository users;
    private final SosStatusEventRepository events;

    @PostMapping
    public ResponseEntity<?> sendSOS(
            Authentication authentication,
            @RequestBody SosRequest request){

        sosService.sendSOS(authentication, request);

        return ResponseEntity.ok("SOS Sent");
    }

    @org.springframework.web.bind.annotation.GetMapping("/trip/{tripId}")
    @Transactional(readOnly = true)
    public List<Map<String,Object>> history(@PathVariable Long tripId, @RequestParam(required=false) SosAlert.Status status, Authentication auth) {
        access.requireApprovedMember(auth.getName(), tripId);
        return alerts.findByTripIdOrderByCreatedAtDesc(tripId).stream().filter(a->status==null||a.getStatus()==status).map(this::dto).toList();
    }

    @GetMapping("/{id}") @Transactional(readOnly=true)
    public Map<String,Object> detail(@PathVariable Long id,Authentication auth){SosAlert a=authorizedAlert(id,auth);return dto(a);}

    @org.springframework.web.bind.annotation.PostMapping("/{id}/acknowledge")
    @Transactional public Map<String,Object> acknowledge(@PathVariable Long id, Authentication auth) {
        SosAlert alert = authorizedAlert(id, auth);
        if (alert.getStatus() == SosAlert.Status.RESOLVED) throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.CONFLICT, "Resolved alert cannot be acknowledged");
        var actor=users.findByEmail(auth.getName()).orElseThrow();
        events.save(new SosStatusEvent(alert,alert.getStatus(),SosAlert.Status.ACKNOWLEDGED,actor));
        alert.setStatus(SosAlert.Status.ACKNOWLEDGED);
        alert.setAcknowledgedBy(actor);
        alert.setAcknowledgedAt(LocalDateTime.now());
        SosAlert saved = alerts.save(alert);
        return dto(saved);
    }

    @org.springframework.web.bind.annotation.PostMapping("/{id}/resolve")
    @Transactional public Map<String,Object> resolve(@PathVariable Long id, Authentication auth) {
        SosAlert alert = authorizedAlert(id, auth);
        var actor=users.findByEmail(auth.getName()).orElseThrow();
        events.save(new SosStatusEvent(alert,alert.getStatus(),SosAlert.Status.RESOLVED,actor));
        alert.setStatus(SosAlert.Status.RESOLVED);
        alert.setResolvedBy(actor);
        alert.setResolvedAt(LocalDateTime.now());
        return dto(alerts.save(alert));
    }

    @GetMapping("/{id}/history") @Transactional(readOnly=true)
    public List<Map<String,Object>> statusHistory(@PathVariable Long id,Authentication auth){SosAlert a=authorizedAlert(id,auth);return events.findByAlertIdOrderByCreatedAtAsc(a.getId()).stream().map(e->Map.<String,Object>of("id",e.getId(),"previousStatus",Objects.toString(e.getPreviousStatus(),""),"status",e.getNewStatus().name(),"actor",Map.of("userId",e.getActor().getId(),"name",e.getActor().getName()),"createdAt",e.getCreatedAt())).toList();}

    private Map<String,Object> dto(SosAlert a){return Map.ofEntries(Map.entry("id",a.getId()),Map.entry("tripId",a.getTripId()),Map.entry("status",a.getStatus().name()),Map.entry("createdAt",a.getCreatedAt()),Map.entry("latitude",a.getLatitude()),Map.entry("longitude",a.getLongitude()),Map.entry("locationName",Objects.toString(a.getLocationName(),"")),Map.entry("reporter",Map.of("userId",a.getUser().getId(),"name",a.getUser().getName())),Map.entry("acknowledgedBy",a.getAcknowledgedBy()==null?Map.of():Map.of("userId",a.getAcknowledgedBy().getId(),"name",a.getAcknowledgedBy().getName())),Map.entry("acknowledgedAt",Objects.toString(a.getAcknowledgedAt(),"")),Map.entry("resolvedBy",a.getResolvedBy()==null?Map.of():Map.of("userId",a.getResolvedBy().getId(),"name",a.getResolvedBy().getName())),Map.entry("resolvedAt",Objects.toString(a.getResolvedAt(),"")));}

    private SosAlert authorizedAlert(Long id, Authentication auth) {
        SosAlert alert = alerts.findById(id).orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND, "SOS alert not found"));
        access.requireApprovedMember(auth.getName(), alert.getTripId());
        return alert;
    }

}
