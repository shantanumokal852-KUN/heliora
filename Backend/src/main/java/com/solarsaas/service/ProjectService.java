package com.solarsaas.service;

import com.solarsaas.dto.CreateProjectRequest;
import com.solarsaas.dto.ProjectResponse;
import com.solarsaas.model.Organization;
import com.solarsaas.model.Project;
import com.solarsaas.model.ProjectBoundary;
import com.solarsaas.repository.OrganizationRepository;
import com.solarsaas.repository.ProjectBoundaryRepository;
import com.solarsaas.repository.ProjectRepository;
import lombok.RequiredArgsConstructor;
import org.locationtech.jts.io.geojson.GeoJsonWriter;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProjectService {
    private final ProjectRepository projectRepository;
    private final ProjectBoundaryRepository projectBoundaryRepository;
    private final OrganizationRepository organizationRepository;

    @Transactional
    public ProjectResponse createProject(CreateProjectRequest req, UUID orgId) {
        Organization organization = organizationRepository.findById(orgId)
                .orElseThrow(() -> new IllegalArgumentException("Organization not found with ID: " + orgId));

        String location = (req.getLocation() != null && !req.getLocation().isBlank())
                ? req.getLocation()
                : "Unspecified";

        Project project = Project.builder()
                .name(req.getName())
                .description(req.getDescription())
                .targetCapacityMw(req.getTargetCapacityMw())
                .location(location)
                .status("DRAFT")
                .organization(organization)
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();

        Project savedProject = projectRepository.save(project);
        return mapToResponse(savedProject, null);
    }

    @Transactional(readOnly = true)
    public List<ProjectResponse> listProjectsByOrg(UUID orgId) {
        List<Project> projects = projectRepository.findByOrganizationId(orgId);
        return projects.stream().map(project -> {
            ProjectBoundary boundary = projectBoundaryRepository.findByProjectId(project.getId()).orElse(null);
            return mapToResponse(project, boundary);
        }).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public ProjectResponse getProjectById(UUID projectId, UUID orgId) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new IllegalArgumentException("Project not found with ID: " + projectId));

        if (!project.getOrganization().getId().equals(orgId)) {
            throw new IllegalArgumentException("Access denied: Project does not belong to your organization.");
        }

        ProjectBoundary boundary = projectBoundaryRepository.findByProjectId(projectId).orElse(null);
        return mapToResponse(project, boundary);
    }

    public ProjectResponse mapToResponse(Project project, ProjectBoundary boundary) {
        String boundaryGeoJson = null;
        Double usableAreaSqm = null;

        if (boundary != null) {
            usableAreaSqm = boundary.getUsableAreaSqm();
            if (boundary.getBoundaryGeom() != null) {
                GeoJsonWriter writer = new GeoJsonWriter();
                boundaryGeoJson = writer.write(boundary.getBoundaryGeom());
            }
        }

        return ProjectResponse.builder()
                .id(project.getId())
                .name(project.getName())
                .description(project.getDescription())
                .targetCapacityMw(project.getTargetCapacityMw())
                .location(project.getLocation())
                .status(project.getStatus())
                .usableAreaSqm(usableAreaSqm)
                .boundaryGeoJson(boundaryGeoJson)
                .createdAt(project.getCreatedAt())
                .build();
    }
}
