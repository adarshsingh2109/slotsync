package com.slotsync.service;

import com.slotsync.dto.CreateReservationRequest;
import com.slotsync.dto.ReservationResponse;
import com.slotsync.entity.Reservation;
import com.slotsync.entity.Resource;
import com.slotsync.entity.Slot;
import com.slotsync.entity.User;
import com.slotsync.repository.ReservationRepository;
import com.slotsync.repository.ResourceRepository;
import com.slotsync.repository.SlotRepository;
import com.slotsync.repository.UserRepository;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import com.slotsync.dto.BookingResult;
import java.time.Instant;
import java.util.List;

@Service
public class ReservationService {

    private final ReservationRepository reservationRepository;
    private final SlotRepository slotRepository;
    private final UserRepository userRepository;
    private final ResourceRepository resourceRepository;

    public ReservationService(
            ReservationRepository reservationRepository,
            SlotRepository slotRepository,
            UserRepository userRepository,
            ResourceRepository resourceRepository) {

        this.reservationRepository = reservationRepository;
        this.slotRepository = slotRepository;
        this.userRepository = userRepository;
        this.resourceRepository = resourceRepository;
    }

    @Transactional
    public BookingResult createReservation(
            Long userId,
            CreateReservationRequest request,
            String idempotencyKey) {

        if (idempotencyKey != null
                && !idempotencyKey.matches("[A-Za-z0-9._:-]{1,128}")) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Invalid idempotency key");
        }

        var userLookup = idempotencyKey == null
                ? userRepository.findById(userId)
                : userRepository.findUserById(userId);

        User user = userLookup.orElseThrow(
                () -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "User not found"));

        // Check for a previously successful request
        if (idempotencyKey != null) {

            Reservation existing = reservationRepository
                    .findByUser_IdAndIdempotencyKey(userId, idempotencyKey)
                    .orElse(null);

            if (existing != null) {

                if (!existing.getSlot().getId().equals(request.slotId())) {
                    throw new ResponseStatusException(
                            HttpStatus.CONFLICT,
                            "Idempotency key already used for a different slot");
                }

                return new BookingResult(toResponse(existing), true);
            }
        }

        // Acquire locks for a new booking
        Slot slot = slotRepository.findByIdForUpdate(request.slotId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Slot not found"));

        Resource resource = resourceRepository
                .findByIdForShare(slot.getResource().getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Resource not found"));

        if (!resource.isActive()) {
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

        Reservation reservation =
                new Reservation(user, slot, idempotencyKey);

        try {
            Reservation saved =
                    reservationRepository.saveAndFlush(reservation);

            return new BookingResult(toResponse(saved), false);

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