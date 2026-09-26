package com.solarsaas.service;

import com.solarsaas.dto.GenerateLayoutRequest;
import com.solarsaas.dto.LayoutResponse;
import com.solarsaas.entity.ExclusionZone;
import com.solarsaas.model.LayoutConfiguration;
import com.solarsaas.model.Project;
import com.solarsaas.model.ProjectBoundary;
import com.solarsaas.repository.ExclusionZoneRepository;
import com.solarsaas.repository.LayoutConfigurationRepository;
import com.solarsaas.repository.ProjectBoundaryRepository;
import com.solarsaas.repository.ProjectRepository;
import com.solarsaas.spatial.SolarLayoutEngine;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class LayoutService {

    private final ProjectRepository projectRepository;
    private final ProjectBoundaryRepository projectBoundaryRepository;
    private final LayoutConfigurationRepository layoutConfigurationRepository;
    private final ExclusionZoneRepository exclusionZoneRepository;
    private final SolarLayoutEngine solarLayoutEngine;

    @Transactional
    public LayoutResponse generateLayout(UUID projectId, GenerateLayoutRequest req, UUID orgId) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new IllegalArgumentException("Project not found with ID: " + projectId));

        if (!project.getOrganization().getId().equals(orgId)) {
            throw new IllegalArgumentException("Access denied: Project does not belong to your organization.");
        }

        ProjectBoundary boundary = projectBoundaryRepository.findByProjectId(projectId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Project has no defined spatial boundary. Upload a boundary first."));

        if (boundary.getBoundaryGeom() == null) {
            throw new IllegalArgumentException("Project spatial boundary geometry is invalid or empty.");
        }

        List<ExclusionZone> exclusions = exclusionZoneRepository.findByProjectId(projectId);

        LayoutConfiguration config = LayoutConfiguration.builder()
                .project(project)
                .name(req.getName() != null && !req.getName().isBlank() ? req.getName() : "Solar Layout Configuration")
                .moduleWattage(req.getModuleWattage() != null ? req.getModuleWattage() : 550.0)
                .moduleWidthM(req.getModuleWidthM() != null ? req.getModuleWidthM() : 1.134)
                .moduleLengthM(req.getModuleLengthM() != null ? req.getModuleLengthM() : 2.278)
                .modulesPerRow(req.getModulesPerRow() != null ? req.getModulesPerRow() : 28)
                .stringsOrRowsHigh(req.getStringsOrRowsHigh() != null ? req.getStringsOrRowsHigh() : 2)
                .tiltAngleDeg(req.getTiltAngleDeg() != null ? req.getTiltAngleDeg() : 15.0)
                .azimuthDeg(req.getAzimuthDeg() != null ? req.getAzimuthDeg() : 180.0)
                .pitchM(req.getPitchM() != null ? req.getPitchM() : 6.0)
                .tableGapM(req.getTableGapM() != null ? req.getTableGapM() : 0.5)
                .setbackM(req.getSetbackM() != null ? req.getSetbackM() : 5.0)
                .createdAt(Instant.now())
                .build();

        SolarLayoutEngine.LayoutResult result = solarLayoutEngine.generateLayout(
                boundary.getBoundaryGeom(),
                config,
                boundary.getUsableAreaSqm() != null ? boundary.getUsableAreaSqm() : 0.0,
                exclusions);

        config.setTotalTables(result.getTotalTables());
        config.setTotalModules(result.getTotalModules());
        config.setTotalCapacityMwp(result.getTotalCapacityMwp());
        config.setGroundCoverageRatio(result.getGroundCoverageRatio());
        config.setLayoutGeoJson(result.getGeoJson());

        LayoutConfiguration savedConfig = layoutConfigurationRepository.save(config);
        return mapToResponse(savedConfig);
    }

    @Transactional(readOnly = true)
    public LayoutResponse getActiveLayout(UUID projectId, UUID orgId) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new IllegalArgumentException("Project not found with ID: " + projectId));

        if (!project.getOrganization().getId().equals(orgId)) {
            throw new IllegalArgumentException("Access denied: Project does not belong to your organization.");
        }

        LayoutConfiguration config = layoutConfigurationRepository.findFirstByProjectIdOrderByCreatedAtDesc(projectId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No layout configuration generated for project ID: " + projectId));

        return mapToResponse(config);
    }

    private LayoutResponse mapToResponse(LayoutConfiguration config) {
        return LayoutResponse.builder()
                .id(config.getId())
                .projectId(config.getProject().getId())
                .name(config.getName())
                .moduleWattage(config.getModuleWattage())
                .moduleWidthM(config.getModuleWidthM())
                .moduleLengthM(config.getModuleLengthM())
                .modulesPerRow(config.getModulesPerRow())
                .stringsOrRowsHigh(config.getStringsOrRowsHigh())
                .tiltAngleDeg(config.getTiltAngleDeg())
                .azimuthDeg(config.getAzimuthDeg())
                .pitchM(config.getPitchM())
                .tableGapM(config.getTableGapM())
                .setbackM(config.getSetbackM())
                .totalTables(config.getTotalTables())
                .totalModules(config.getTotalModules())
                .totalCapacityMwp(config.getTotalCapacityMwp())
                .groundCoverageRatio(config.getGroundCoverageRatio())
                .layoutGeoJson(config.getLayoutGeoJson())
                .createdAt(config.getCreatedAt())
                .build();
    }
}
