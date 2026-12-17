package com.slotsync.controller;

import com.slotsync.dto.CreateSlotRequest;
import com.slotsync.dto.SlotResponse;
import com.slotsync.service.SlotService;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class SlotController {

    private final SlotService slotService;

    public SlotController(SlotService slotService) {
        this.slotService = slotService;
    }

    @PostMapping("/admin/slots")
    @ResponseStatus(HttpStatus.CREATED)
    public SlotResponse createSlot(
            @Valid @RequestBody CreateSlotRequest request) {

        return slotService.createSlot(request);
    }

    @GetMapping("/resources/{resourceId}/slots")
    public List<SlotResponse> getFutureSlots(
            @PathVariable("resourceId") Long resourceId) {

        return slotService.getFutureSlots(resourceId);
    }

    @GetMapping("/resources/{resourceId}/slots/available")
    public List<SlotResponse> getAvailableSlots(
            @PathVariable("resourceId") Long resourceId) {

        return slotService.getAvailableSlots(resourceId);
    }
}