package com.slotsync.repository;

import com.slotsync.entity.Reservation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ReservationRepository
        extends JpaRepository<Reservation, Long> {

    boolean existsBySlot_IdAndStatus(
            Long slotId, Reservation.Status status);

    List<Reservation> findByUser_IdOrderByCreatedAtDesc(
            Long userId);

    Optional<Reservation> findByIdAndUser_Id(
            Long id, Long userId);
}