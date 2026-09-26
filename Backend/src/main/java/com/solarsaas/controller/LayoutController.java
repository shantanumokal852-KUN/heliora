package com.solarsaas.controller;

import com.solarsaas.dto.GenerateLayoutRequest;
import com.solarsaas.dto.LayoutResponse;
import com.solarsaas.model.Project;
import com.solarsaas.model.User;
import com.solarsaas.repository.ProjectRepository;
import com.solarsaas.service.DxfExportService;
import com.solarsaas.service.LayoutService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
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
    private final DxfExportService dxfExportService;
    private final ProjectRepository projectRepository;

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
            @RequestBody(required = false) GenerateLayoutRequest request) {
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

    @GetMapping("/export/dxf")
    public ResponseEntity<byte[]> exportLayoutDxf(@PathVariable UUID projectId) {
        UUID orgId = getAuthenticatedOrgId();
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new IllegalArgumentException("Project not found with ID: " + projectId));

        if (!project.getOrganization().getId().equals(orgId)) {
            throw new IllegalArgumentException("Access denied: Project does not belong to your organization.");
        }

        byte[] dxfBytes = dxfExportService.generateDxf(projectId);
        String safeName = project.getName() != null ? project.getName().replaceAll("[^a-zA-Z0-9_-]", "_") : "project";
        String filename = safeName + "_layout.dxf";

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_TYPE, "application/dxf")
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .body(dxfBytes);
    }
}
