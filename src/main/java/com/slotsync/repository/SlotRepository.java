package com.slotsync.repository;

import com.slotsync.entity.Slot;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;

public interface SlotRepository extends JpaRepository<Slot, Long> {

    List<Slot> findByResource_IdAndStartTimeAfterOrderByStartTimeAsc(
            Long resourceId, Instant now);

    boolean existsByResource_IdAndStartTimeLessThanAndEndTimeGreaterThan(
            Long resourceId, Instant endTime, Instant startTime);
}