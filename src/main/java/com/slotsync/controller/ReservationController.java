package com.slotsync.controller;

import com.slotsync.dto.BookingResult;
import com.slotsync.dto.CreateReservationRequest;
import com.slotsync.dto.ReservationResponse;
import com.slotsync.service.ReservationService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/reservations")
public class ReservationController {

    private final ReservationService reservationService;

    public ReservationController(
            ReservationService reservationService) {

        this.reservationService = reservationService;
    }

    @PostMapping
    public ResponseEntity<ReservationResponse> createReservation(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CreateReservationRequest request,
            @RequestHeader(
                    value = "Idempotency-Key",
                    required = false)
            String idempotencyKey) {

        Long userId = Long.valueOf(jwt.getSubject());

        BookingResult result = reservationService.createReservation(
                userId, request, idempotencyKey);

        HttpStatus status = result.replayed()
                ? HttpStatus.OK
                : HttpStatus.CREATED;

        return ResponseEntity
                .status(status)
                .body(result.reservation());
    }

    @GetMapping("/me")
    public List<ReservationResponse> getMyReservations(
            @AuthenticationPrincipal Jwt jwt) {

        Long userId = Long.valueOf(jwt.getSubject());

        return reservationService.getMyReservations(userId);
    }

    @PatchMapping("/{id}/cancel")
    public ReservationResponse cancelReservation(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable("id") Long id) {

        Long userId = Long.valueOf(jwt.getSubject());

        return reservationService.cancelReservation(userId, id);
    }
}