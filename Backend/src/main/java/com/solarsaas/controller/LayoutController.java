package com.solarsaas.controller;

import com.solarsaas.dto.GenerateLayoutRequest;
import com.solarsaas.dto.LayoutResponse;
import com.solarsaas.model.User;
import com.solarsaas.service.LayoutService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/projects/{projectId}/layouts")
@RequiredArgsConstructor
public class LayoutController {

    private final LayoutService layoutService;

    private UUID getAuthenticatedOrgId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof User user)) {
            throw new IllegalStateException("User authentication session invalid or unauthenticated.");
        }
        if (user.getOrganization() == null) {
            throw new IllegalStateException("Authenticated user is not assigned to an organization.");
        }
        return user.getOrganization().getId();
    }

    @PostMapping("/generate")
    public ResponseEntity<LayoutResponse> generateLayout(
            @PathVariable UUID projectId,
            @RequestBody(required = false) GenerateLayoutRequest request
    ) {
        UUID orgId = getAuthenticatedOrgId();
        if (request == null) {
            request = new GenerateLayoutRequest();
        }
        LayoutResponse response = layoutService.generateLayout(projectId, request, orgId);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/active")
    public ResponseEntity<LayoutResponse> getActiveLayout(@PathVariable UUID projectId) {
        UUID orgId = getAuthenticatedOrgId();
        LayoutResponse response = layoutService.getActiveLayout(projectId, orgId);
        return ResponseEntity.ok(response);
    }
}
