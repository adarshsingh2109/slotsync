package com.slotsync.service;

import com.slotsync.dto.CreateSlotRequest;
import com.slotsync.dto.SlotResponse;
import com.slotsync.entity.Resource;
import com.slotsync.entity.Slot;
import com.slotsync.repository.ResourceRepository;
import com.slotsync.repository.SlotRepository;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;

@Service
public class SlotService {

    private final SlotRepository slotRepository;
    private final ResourceRepository resourceRepository;

    public SlotService(SlotRepository slotRepository,
                       ResourceRepository resourceRepository) {
        this.slotRepository = slotRepository;
        this.resourceRepository = resourceRepository;
    }

    @Transactional
    public SlotResponse createSlot(CreateSlotRequest request) {

        if (!request.endTime().isAfter(request.startTime())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "End time must be after start time");
        }

        if (!request.startTime().isAfter(Instant.now())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Start time must be in the future");
        }

        Resource resource = resourceRepository
                .findById(request.resourceId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Resource not found"));

        if (!resource.isActive()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Resource is inactive");
        }

        boolean overlap = slotRepository
                .existsByResource_IdAndStartTimeLessThanAndEndTimeGreaterThan(
                        resource.getId(),
                        request.endTime(),
                        request.startTime());

        if (overlap) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Slot overlaps an existing slot");
        }

        Slot slot = new Slot(
                resource,
                request.startTime(),
                request.endTime());

        try {
            return toResponse(slotRepository.saveAndFlush(slot));
        } catch (DataIntegrityViolationException e) {
            if (e.getCause() instanceof ConstraintViolationException violation
                    && "uq_resource_slot".equals(violation.getConstraintName())) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT, "Slot already exists");
            }
            throw e;
        }
    }

    @Transactional(readOnly = true)
    public List<SlotResponse> getFutureSlots(Long resourceId) {

        Resource resource = resourceRepository.findById(resourceId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Resource not found"));

        if (!resource.isActive()) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Active resource not found");
        }

        return slotRepository
                .findByResource_IdAndStartTimeAfterOrderByStartTimeAsc(
                        resourceId, Instant.now())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    private SlotResponse toResponse(Slot slot) {
        return new SlotResponse(
                slot.getId(),
                slot.getResource().getId(),
                slot.getStartTime(),
                slot.getEndTime(),
                slot.getCreatedAt()
        );
    }
}