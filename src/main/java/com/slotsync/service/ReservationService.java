package com.slotsync.service;

import com.slotsync.dto.CreateReservationRequest;
import com.slotsync.dto.ReservationResponse;
import com.slotsync.entity.Reservation;
import com.slotsync.entity.Slot;
import com.slotsync.entity.User;
import com.slotsync.repository.ReservationRepository;
import com.slotsync.repository.SlotRepository;
import com.slotsync.repository.UserRepository;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;

@Service
public class ReservationService {

    private final ReservationRepository reservationRepository;
    private final SlotRepository slotRepository;
    private final UserRepository userRepository;

    public ReservationService(
            ReservationRepository reservationRepository,
            SlotRepository slotRepository,
            UserRepository userRepository) {

        this.reservationRepository = reservationRepository;
        this.slotRepository = slotRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public ReservationResponse createReservation(
            Long userId, CreateReservationRequest request) {

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "User not found"));

        Slot slot = slotRepository.findById(request.slotId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Slot not found"));

        if (!slot.getResource().isActive()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Resource is inactive");
        }

        if (!slot.getStartTime().isAfter(Instant.now())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Slot has already started");
        }

        boolean alreadyBooked = reservationRepository
                .existsBySlot_IdAndStatus(
                        slot.getId(), Reservation.Status.CONFIRMED);

        if (alreadyBooked) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Slot is already booked");
        }

        Reservation reservation = new Reservation(user, slot);

        try {
            return toResponse(
                    reservationRepository.saveAndFlush(reservation));
        } catch (DataIntegrityViolationException e) {
            if (e.getCause() instanceof ConstraintViolationException violation
                    && "uq_active_reservation_per_slot"
                    .equals(violation.getConstraintName())) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT, "Slot is already booked");
            }
            throw e;
        }
    }

    @Transactional(readOnly = true)
    public List<ReservationResponse> getMyReservations(Long userId) {

        return reservationRepository
                .findByUser_IdOrderByCreatedAtDesc(userId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public ReservationResponse cancelReservation(
            Long userId, Long reservationId) {

        Reservation reservation = reservationRepository
                .findByIdAndUser_Id(reservationId, userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Reservation not found"));

        if (reservation.getStatus() != Reservation.Status.CONFIRMED) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only confirmed reservations can be cancelled");
        }

        if (!reservation.getSlot().getStartTime().isAfter(Instant.now())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Slot has already started");
        }

        reservation.cancel();

        return toResponse(reservation);
    }

    private ReservationResponse toResponse(Reservation reservation) {

        Slot slot = reservation.getSlot();

        return new ReservationResponse(
                reservation.getId(),
                reservation.getUser().getId(),
                slot.getId(),
                slot.getResource().getId(),
                slot.getResource().getName(),
                reservation.getStatus().name(),
                slot.getStartTime(),
                slot.getEndTime(),
                reservation.getCreatedAt(),
                reservation.getExpiresAt()
        );
    }
}