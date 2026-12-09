package com.witkowski.flightreservation.controller;


import com.witkowski.flightreservation.dto.ReservationCreateRequest;
import com.witkowski.flightreservation.dto.ReservationResponse;
import com.witkowski.flightreservation.dto.ReservationUpdateRequest;
import com.witkowski.flightreservation.service.ReservationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/reservations")
public class ReservationController {

    private final ReservationService reservationService;

    @PostMapping
    public ResponseEntity<ReservationResponse> createReservation(@Valid @RequestBody ReservationCreateRequest request){
         ReservationResponse created = reservationService.create(request);
         return ResponseUtils.created(created.reservationNumber(),created);
    }
    @GetMapping
    public Page<ReservationResponse> getAllReservations(@ParameterObject Pageable pageable){
        return reservationService.findAll(pageable);
    }
    @GetMapping("/{reservationNumber}")
    public ReservationResponse getReservation(@PathVariable String reservationNumber){
        return  reservationService.findByNumber(reservationNumber);
    }
    @PatchMapping("/{reservationNumber}")
    public ReservationResponse updateReservation(@PathVariable String reservationNumber, @Valid @RequestBody ReservationUpdateRequest request){
        return  reservationService.updateSeat(reservationNumber,request);
    }
    @DeleteMapping("/{reservationNumber}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancelReservation(@PathVariable String reservationNumber){
         reservationService.cancel(reservationNumber);

    }


}
