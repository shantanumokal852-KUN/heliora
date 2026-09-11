package com.solarsaas.controller;

import com.solarsaas.dto.CreateExclusionRequest;
import com.solarsaas.dto.ExclusionResponse;
import com.solarsaas.entity.ExclusionZone;
import com.solarsaas.model.Project;
import com.solarsaas.model.User;
import com.solarsaas.repository.ExclusionZoneRepository;
import com.solarsaas.repository.ProjectRepository;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.locationtech.jts.geom.Geometry;
import org.locationtech.jts.io.geojson.GeoJsonReader;
import org.locationtech.jts.io.geojson.GeoJsonWriter;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/projects/{projectId}/exclusions")
@RequiredArgsConstructor
public class ExclusionZoneController {

    private final ExclusionZoneRepository exclusionZoneRepository;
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

    private Project getProjectAndVerifyOrg(UUID projectId, UUID orgId) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new IllegalArgumentException("Project not found with ID: " + projectId));

        if (!project.getOrganization().getId().equals(orgId)) {
            throw new IllegalArgumentException("Access denied: Project does not belong to your organization.");
        }
        return project;
    }

    @PostMapping
    @Transactional
    public ResponseEntity<ExclusionResponse> createExclusionZone(
            @PathVariable UUID projectId,
            @Valid @RequestBody CreateExclusionRequest request
    ) {
        UUID orgId = getAuthenticatedOrgId();
        Project project = getProjectAndVerifyOrg(projectId, orgId);

        Geometry geom;
        try {
            GeoJsonReader reader = new GeoJsonReader();
            geom = reader.read(request.getGeoJson());
            if (geom == null || geom.isEmpty()) {
                throw new IllegalArgumentException("Exclusion zone geometry cannot be empty.");
            }
            if (geom.getSRID() != 0 && geom.getSRID() != 4326) {
                throw new IllegalArgumentException("Exclusion zone geometry must use SRID 4326.");
            }
            geom.setSRID(4326);
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalArgumentException("Failed to parse GeoJSON geometry: " + e.getMessage(), e);
        }

        Double setbackM = request.getSetbackM() != null ? request.getSetbackM() : 2.0;

        ExclusionZone zone = ExclusionZone.builder()
                .project(project)
                .name(request.getName())
                .type(request.getType())
                .geom(geom)
                .setbackM(setbackM)
                .build();

        ExclusionZone saved = exclusionZoneRepository.save(zone);
        return ResponseEntity.status(HttpStatus.CREATED).body(mapToResponse(saved));
    }

    @GetMapping
    @Transactional(readOnly = true)
    public ResponseEntity<List<ExclusionResponse>> getExclusionZones(@PathVariable UUID projectId) {
        UUID orgId = getAuthenticatedOrgId();
        getProjectAndVerifyOrg(projectId, orgId);

        List<ExclusionZone> zones = exclusionZoneRepository.findByProjectId(projectId);
        List<ExclusionResponse> responseList = zones.stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());

        return ResponseEntity.ok(responseList);
    }

    @DeleteMapping("/{id}")
    @Transactional
    public ResponseEntity<Void> deleteExclusionZone(@PathVariable UUID projectId, @PathVariable UUID id) {
        UUID orgId = getAuthenticatedOrgId();
        getProjectAndVerifyOrg(projectId, orgId);

        exclusionZoneRepository.deleteByIdAndProjectId(id, projectId);
        return ResponseEntity.noContent().build();
    }

    private ExclusionResponse mapToResponse(ExclusionZone zone) {
        GeoJsonWriter writer = new GeoJsonWriter();
        String geoJson = zone.getGeom() != null ? writer.write(zone.getGeom()) : null;
        return ExclusionResponse.builder()
                .id(zone.getId())
                .name(zone.getName())
                .type(zone.getType())
                .geoJson(geoJson)
                .setbackM(zone.getSetbackM())
                .build();
    }
}
