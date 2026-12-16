package com.slotsync.dto;

import java.time.Instant;

public record ReservationResponse(
        Long id,
        Long userId,
        Long slotId,
        Long resourceId,
        String resourceName,
        String status,
        Instant startTime,
        Instant endTime,
        Instant createdAt,
        Instant expiresAt
) {
}