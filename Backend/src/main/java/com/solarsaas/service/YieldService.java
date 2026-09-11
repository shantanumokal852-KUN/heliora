package com.solarsaas.service;

import com.solarsaas.dto.YieldResponse;
import com.solarsaas.model.LayoutConfiguration;
import com.solarsaas.model.Project;
import com.solarsaas.model.ProjectBoundary;
import com.solarsaas.repository.LayoutConfigurationRepository;
import com.solarsaas.repository.ProjectBoundaryRepository;
import com.solarsaas.repository.ProjectRepository;
import com.solarsaas.yield.SolarYieldEngine;
import com.solarsaas.yield.YieldCalculationResult;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class YieldService {

    private final ProjectRepository projectRepository;
    private final ProjectBoundaryRepository projectBoundaryRepository;
    private final LayoutConfigurationRepository layoutConfigurationRepository;
    private final SolarYieldEngine solarYieldEngine;

    @Transactional(readOnly = true)
    public YieldResponse calculateProjectYield(UUID projectId, UUID orgId) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new IllegalArgumentException("Project not found with ID: " + projectId));

        if (!project.getOrganization().getId().equals(orgId)) {
            throw new IllegalArgumentException("Access denied: Project does not belong to your organization.");
        }

        LayoutConfiguration activeLayout = layoutConfigurationRepository
                .findFirstByProjectIdOrderByCreatedAtDesc(projectId)
                .orElseThrow(() -> new IllegalArgumentException("No layout configuration generated for project ID: " + projectId + ". Generate a layout first."));

        double capacityMwp = activeLayout.getTotalCapacityMwp() != null ? activeLayout.getTotalCapacityMwp() : 0.0;
        double tiltDeg = activeLayout.getTiltAngleDeg() != null ? activeLayout.getTiltAngleDeg() : 15.0;

        double latitude = 18.72; // Default baseline latitude
        ProjectBoundary boundary = projectBoundaryRepository.findByProjectId(projectId).orElse(null);
        if (boundary != null && boundary.getBoundaryGeom() != null && !boundary.getBoundaryGeom().isEmpty()) {
            latitude = boundary.getBoundaryGeom().getCentroid().getY();
        }

        YieldCalculationResult result = solarYieldEngine.calculateYield(capacityMwp, tiltDeg, latitude);

        return YieldResponse.builder()
                .specificYieldKwhPerKwp(result.getSpecificYieldKwhPerKwp())
                .performanceRatioPercent(result.getPerformanceRatioPercent())
                .annualGenerationGwh(result.getAnnualGenerationGwh())
                .monthlyGenerationMwh(result.getMonthlyGenerationMwh())
                .totalLossesPercent(result.getTotalLossesPercent())
                .build();
    }
}
