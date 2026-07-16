package org.project.spiti_valley.auth.controller;

import lombok.RequiredArgsConstructor;
import org.project.spiti_valley.auth.entity.Itinerary;
import org.project.spiti_valley.auth.entity.Traveller;
import org.project.spiti_valley.auth.entity.Trip;
import org.project.spiti_valley.auth.repository.TripMemberRepository;
import org.project.spiti_valley.auth.repository.TripRepository;
import org.project.spiti_valley.auth.service.MemberService;
import org.project.spiti_valley.auth.service.TripService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/trip")
public class TripController {

    private final TripService tripService;
    private final TripRepository tripRepository;
    private final TripMemberRepository tripMemberRepository;
    private final MemberService memberService;
    @GetMapping("/id")
    public Trip getTrip(@PathVariable Long id) {

        return tripService.getTrip(id);

    }
    @GetMapping("/{id}/members")
    public List<Traveller> getMembers(@PathVariable Long id){

        return tripService.getMembers(id);

    }
    @GetMapping
    public Trip getTrip(){

        return tripRepository.findById(1L)
                .orElseThrow(
                        ()->new RuntimeException("Trip not found")
                );
    }
    @GetMapping("/itinerary")
    public List<Itinerary> getItinerary(){

        return tripService.getTripItinerary();

    }
    @GetMapping("/members")
    public List<Traveller> getMembers(){

        return tripMemberRepository.findByTripId(1L);

    }
    @DeleteMapping("/{id}")
    public ResponseEntity<?> removeMember(@PathVariable Long id) {

        memberService.removeMember(Math.toIntExact(id));

        return ResponseEntity.ok("Member removed successfully");
    }

}
