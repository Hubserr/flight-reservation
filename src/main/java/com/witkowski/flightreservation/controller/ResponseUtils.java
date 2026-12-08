package com.witkowski.flightreservation.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

final class ResponseUtils {

    private ResponseUtils() {
    }

    static <T> ResponseEntity<T> created(Object identifier, T body) {
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(identifier)
                .toUri();
        return ResponseEntity.created(location).body(body);
    }
}