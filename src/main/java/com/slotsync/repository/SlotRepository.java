package com.slotsync.repository;

import com.slotsync.entity.Slot;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;
import com.slotsync.entity.Reservation;

public interface SlotRepository extends JpaRepository<Slot, Long> {

    List<Slot> findByResource_IdAndStartTimeAfterOrderByStartTimeAsc(
            Long resourceId, Instant now);

    boolean existsByResource_IdAndStartTimeLessThanAndEndTimeGreaterThan(
            Long resourceId, Instant endTime, Instant startTime);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM Slot s WHERE s.id = :id")
    Optional<Slot> findByIdForUpdate(@Param("id") Long id);
    @Query("""
        SELECT s FROM Slot s
        WHERE s.resource.id = :resourceId
        AND s.startTime > :now
        AND NOT EXISTS (
            SELECT r.id FROM Reservation r
            WHERE r.slot = s
            AND r.status = :status
        )
        ORDER BY s.startTime ASC
        """)
    List<Slot> findAvailableSlots(
            @Param("resourceId") Long resourceId,
            @Param("now") Instant now,
            @Param("status") Reservation.Status status);
}