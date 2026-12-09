package com.witkowski.flightreservation.service;

import org.springframework.stereotype.Component;

import java.security.SecureRandom;

@Component
public class ReservationNumberGenerator {
    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final String PREFIX = "RES-";
    private static final int CODE_LENGTH = 6;
    private final SecureRandom random = new SecureRandom();

    public String generate(){
        StringBuilder sb = new StringBuilder(PREFIX.length()+CODE_LENGTH);
        sb.append(PREFIX);
        for(int i=0; i<CODE_LENGTH;i++){
            int index = random.nextInt(ALPHABET.length());
            sb.append(ALPHABET.charAt(index));
        }
        return sb.toString();
    }

}
