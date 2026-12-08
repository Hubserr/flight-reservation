package com.witkowski.flightreservation.controller;

import com.witkowski.flightreservation.dto.FlightRequest;
import com.witkowski.flightreservation.dto.FlightResponse;
import com.witkowski.flightreservation.service.FlightService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/flights")
@RequiredArgsConstructor
public class FlightController {
    private final FlightService flightService;

    @PostMapping
    public ResponseEntity<FlightResponse> addFlight(@Valid @RequestBody FlightRequest request){
        FlightResponse created = flightService.create(request);
        return ResponseUtils.created(created.id(), created);

    }
    @PutMapping("/{id}")
    public FlightResponse updateFlight(@PathVariable  Long id, @Valid @RequestBody FlightRequest request){
        return flightService.update(id,request);
    }

    @GetMapping
    public Page<FlightResponse> getAllFlights(@ParameterObject Pageable pageable){
        return  flightService.findAll(pageable);
    }
    @GetMapping("/{id}")
    public FlightResponse getFlight(@PathVariable Long id){
        return flightService.findById(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteFlight(@PathVariable Long id){
        flightService.delete(id);
    }
}
