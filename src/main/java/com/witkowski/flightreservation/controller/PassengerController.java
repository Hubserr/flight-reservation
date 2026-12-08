package com.witkowski.flightreservation.controller;

import com.witkowski.flightreservation.dto.PassengerRequest;
import com.witkowski.flightreservation.dto.PassengerResponse;
import com.witkowski.flightreservation.service.PassengerService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/passengers")
@RequiredArgsConstructor
public class PassengerController {
    private final PassengerService passengerService;


    @GetMapping
    public Page<PassengerResponse> getAllPassengers(@ParameterObject Pageable pageable){
        return passengerService.getAllPassengers(pageable);
    }
    @GetMapping("/{id}")
    public PassengerResponse getPassenger(@PathVariable Long id){
        return passengerService.getPassenger(id);
    }

    @PostMapping
    public ResponseEntity<PassengerResponse> addPassenger(@Valid @RequestBody PassengerRequest request){
        PassengerResponse passengerAdded =  passengerService.addPassenger(request);
        return ResponseUtils.created(passengerAdded.id(),passengerAdded);
    }
    @PutMapping("/{id}")
    public PassengerResponse updatePassenger(@PathVariable Long id, @Valid @RequestBody PassengerRequest request){
        return passengerService.updatePassenger(id,request);
    }
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deletePassenger(@PathVariable Long id){
        passengerService.deletePassenger(id);
    }


}
