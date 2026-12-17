package com.slotsync.service;

import com.slotsync.dto.CreateResourceRequest;
import com.slotsync.dto.ResourceResponse;
import com.slotsync.entity.Resource;
import com.slotsync.repository.ResourceRepository;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class ResourceService {

    private final ResourceRepository resourceRepository;

    public ResourceService(ResourceRepository resourceRepository) {
        this.resourceRepository = resourceRepository;
    }

    @Transactional
    public ResourceResponse createResource(CreateResourceRequest request) {

        String name = request.name().strip();

        if (resourceRepository.existsByName(name)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Resource already exists");
        }

        Resource resource = new Resource(name, request.description());

        try {
            return toResponse(resourceRepository.saveAndFlush(resource));
        } catch (DataIntegrityViolationException e) {
            if (e.getCause() instanceof ConstraintViolationException violation
                    && "resources_name_key".equals(violation.getConstraintName())) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT, "Resource already exists");
            }
            throw e;
        }
    }

    @Transactional(readOnly = true)
    public List<ResourceResponse> getActiveResources() {
        return resourceRepository.findByActiveTrue()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ResourceResponse> getAllResources() {
        return resourceRepository.findAll()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public ResourceResponse setResourceActive(Long id, boolean active) {

        Resource resource = resourceRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Resource not found"));

        if (active) {
            resource.activate();
        } else {
            resource.deactivate();
        }

        return toResponse(resource);
    }

    private ResourceResponse toResponse(Resource resource) {
        return new ResourceResponse(
                resource.getId(),
                resource.getName(),
                resource.getDescription(),
                resource.isActive(),
                resource.getCreatedAt()
        );
    }
}