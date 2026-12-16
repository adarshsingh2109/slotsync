package com.slotsync.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CreateReservationRequest(

        @NotNull(message = "Slot ID is required")
        @Positive(message = "Slot ID must be positive")
        Long slotId

) {
}