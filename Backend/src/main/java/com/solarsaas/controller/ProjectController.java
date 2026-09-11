package com.solarsaas.controller;

import com.solarsaas.dto.BoundaryUploadRequest;
import com.solarsaas.dto.CreateProjectRequest;
import com.solarsaas.dto.ProjectResponse;
import com.solarsaas.model.User;
import com.solarsaas.service.BoundaryService;
import com.solarsaas.service.ProjectService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/projects")
@RequiredArgsConstructor
public class ProjectController {

    private final ProjectService projectService;
    private final BoundaryService boundaryService;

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

    @PostMapping
    public ResponseEntity<ProjectResponse> createProject(@Valid @RequestBody CreateProjectRequest request) {
        UUID orgId = getAuthenticatedOrgId();
        ProjectResponse response = projectService.createProject(request, orgId);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    public ResponseEntity<List<ProjectResponse>> listProjects() {
        UUID orgId = getAuthenticatedOrgId();
        List<ProjectResponse> projects = projectService.listProjectsByOrg(orgId);
        return ResponseEntity.ok(projects);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProjectResponse> getProjectById(@PathVariable UUID id) {
        UUID orgId = getAuthenticatedOrgId();
        ProjectResponse project = projectService.getProjectById(id, orgId);
        return ResponseEntity.ok(project);
    }

    @PostMapping("/{id}/boundary")
    public ResponseEntity<ProjectResponse> uploadBoundary(
            @PathVariable UUID id,
            @Valid @RequestBody BoundaryUploadRequest request
    ) {
        UUID orgId = getAuthenticatedOrgId();
        ProjectResponse updatedProject = boundaryService.uploadBoundary(id, request.getGeoJson(), orgId);
        return ResponseEntity.ok(updatedProject);
    }
}
