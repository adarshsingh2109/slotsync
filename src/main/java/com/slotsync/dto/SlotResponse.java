package com.slotsync.dto;

import java.time.Instant;

public record SlotResponse(
        Long id,
        Long resourceId,
        Instant startTime,
        Instant endTime,
        Instant createdAt
) {
}