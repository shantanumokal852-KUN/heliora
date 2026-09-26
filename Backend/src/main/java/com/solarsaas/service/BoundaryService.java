package com.solarsaas.service;

import com.solarsaas.dto.ProjectResponse;
import com.solarsaas.model.Project;
import com.solarsaas.model.ProjectBoundary;
import com.solarsaas.repository.ProjectBoundaryRepository;
import com.solarsaas.repository.ProjectRepository;
import lombok.RequiredArgsConstructor;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.Geometry;
import org.locationtech.jts.io.geojson.GeoJsonReader;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class BoundaryService {
    private final ProjectRepository projectRepository;
    private final ProjectBoundaryRepository projectBoundaryRepository;
    private final ProjectService projectService;

    @Transactional
    public ProjectResponse uploadBoundary(UUID projectId, String geoJson, UUID orgId) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new IllegalArgumentException("Project not found with ID: " + projectId));

        if (!project.getOrganization().getId().equals(orgId)) {
            throw new IllegalArgumentException("Access denied: Project does not belong to your organization.");
        }

        Geometry geometry;
        try {
            GeoJsonReader reader = new GeoJsonReader();
            geometry = reader.read(geoJson);
            geometry.setSRID(4326);
        } catch (Exception e) {
            throw new IllegalArgumentException("Failed to parse GeoJSON geometry: " + e.getMessage(), e);
        }

        if (!geometry.isValid()) {
            throw new IllegalArgumentException(
                    "Invalid spatial boundary geometry (self-intersecting or non-simple topology).");
        }

        Double calculatedArea = null;
        try {
            calculatedArea = projectBoundaryRepository.calculateAreaFromGeoJson(geoJson);
        } catch (Exception e) {
            // Fallback area estimation if native PostGIS query is not available in
            // environment
            calculatedArea = calculateGeodeticAreaSqm(geometry);
        }

        if (calculatedArea == null || calculatedArea <= 0.0) {
            calculatedArea = calculateGeodeticAreaSqm(geometry);
        }

        ProjectBoundary boundary = projectBoundaryRepository.findByProjectId(projectId)
                .orElse(ProjectBoundary.builder()
                        .project(project)
                        .build());

        boundary.setBoundaryGeom(geometry);
        boundary.setUsableAreaSqm(calculatedArea);

        ProjectBoundary savedBoundary = projectBoundaryRepository.save(boundary);
        return projectService.mapToResponse(project, savedBoundary);
    }

    public double calculateGeodeticAreaSqm(Geometry geom) {
        if (geom == null)
            return 0.0;
        Coordinate[] coords = geom.getCoordinates();
        if (coords == null || coords.length < 3)
            return 0.0;

        double avgLatRad = Math.toRadians(geom.getCentroid().getY());
        double metersPerDegreeLat = 111132.92 - 559.82 * Math.cos(2 * avgLatRad) + 1.175 * Math.cos(4 * avgLatRad);
        double metersPerDegreeLon = 111412.84 * Math.cos(avgLatRad) - 93.5 * Math.cos(3 * avgLatRad);

        double area = 0.0;
        int n = coords.length;
        for (int i = 0; i < n - 1; i++) {
            double x1 = coords[i].x * metersPerDegreeLon;
            double y1 = coords[i].y * metersPerDegreeLat;
            double x2 = coords[i + 1].x * metersPerDegreeLon;
            double y2 = coords[i + 1].y * metersPerDegreeLat;
            area += (x1 * y2) - (x2 * y1);
        }
        return Math.abs(area) / 2.0;
    }
}
