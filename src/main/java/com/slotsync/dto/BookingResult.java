package com.slotsync.dto;

public record BookingResult(
        ReservationResponse reservation,
        boolean replayed
) {
}