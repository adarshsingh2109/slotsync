package com.slotsync.entity;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ReservationTest {

    private Reservation reservation;
    private Instant endTime;

    @BeforeEach
    void setUp() {
        User user = mock(User.class);
        Slot slot = mock(Slot.class);

        endTime = Instant.parse("2030-01-01T10:00:00Z");
        when(slot.getEndTime()).thenReturn(endTime);

        reservation = new Reservation(user, slot, "test-key");
    }

    @Test
    void newReservationIsConfirmed() {
        assertEquals(Reservation.Status.CONFIRMED,
                reservation.getStatus());
    }

    @Test
    void reservationExpiresAtSlotEnd() {
        assertEquals(endTime, reservation.getExpiresAt());
    }

    @Test
    void storesIdempotencyKey() {
        assertEquals("test-key", reservation.getIdempotencyKey());
    }

    @Test
    void confirmedReservationCanBeCancelled() {
        reservation.cancel();

        assertEquals(Reservation.Status.CANCELLED,
                reservation.getStatus());
    }

    @Test
    void confirmedReservationCanExpire() {
        reservation.expire();

        assertEquals(Reservation.Status.EXPIRED,
                reservation.getStatus());
    }

    @Test
    void cannotCancelTwice() {
        reservation.cancel();

        assertThrows(IllegalStateException.class,
                reservation::cancel);
    }

    @Test
    void cannotCancelExpiredReservation() {
        reservation.expire();

        assertThrows(IllegalStateException.class,
                reservation::cancel);
    }

    @Test
    void cannotExpireCancelledReservation() {
        reservation.cancel();

        assertThrows(IllegalStateException.class,
                reservation::expire);
    }

    @Test
    void cannotExpireTwice() {
        reservation.expire();

        assertThrows(IllegalStateException.class,
                reservation::expire);
    }
}