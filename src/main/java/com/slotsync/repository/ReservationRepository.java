package com.slotsync.repository;

import com.slotsync.entity.Reservation;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import java.util.List;
import java.util.Optional;

public interface ReservationRepository
        extends JpaRepository<Reservation, Long> {

    boolean existsBySlot_IdAndStatus(
            Long slotId, Reservation.Status status);

    List<Reservation> findByUser_IdOrderByCreatedAtDesc(
            Long userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Reservation> findByIdAndUser_Id(
            Long id, Long userId);
    Optional<Reservation> findByUser_IdAndIdempotencyKey(
            Long userId, String idempotencyKey);
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = """
        UPDATE reservations
        SET status = 'EXPIRED'
        WHERE status = 'CONFIRMED'
        AND expires_at <= CURRENT_TIMESTAMP
        """, nativeQuery = true)
    int expireConfirmedReservations();
}