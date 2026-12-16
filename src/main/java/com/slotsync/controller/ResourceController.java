package com.slotsync.controller;

import com.slotsync.dto.CreateResourceRequest;
import com.slotsync.dto.ResourceResponse;
import com.slotsync.service.ResourceService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class ResourceController {

    private final ResourceService resourceService;

    public ResourceController(ResourceService resourceService) {
        this.resourceService = resourceService;
    }

    @PostMapping("/admin/resources")
    @ResponseStatus(HttpStatus.CREATED)
    public ResourceResponse createResource(
            @Valid @RequestBody CreateResourceRequest request) {

        return resourceService.createResource(request);
    }

    @GetMapping("/resources")
    public List<ResourceResponse> getActiveResources() {
        return resourceService.getActiveResources();
    }

    @GetMapping("/admin/resources")
    public List<ResourceResponse> getAllResources() {
        return resourceService.getAllResources();
    }

    @PatchMapping("/admin/resources/{id}/active")
    public ResourceResponse setResourceActive(
            @PathVariable("id") Long id,
            @RequestParam("active") boolean active) {

        return resourceService.setResourceActive(id, active);
    }
}