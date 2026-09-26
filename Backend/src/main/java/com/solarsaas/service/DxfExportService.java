package com.solarsaas.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.solarsaas.entity.ExclusionZone;
import com.solarsaas.model.LayoutConfiguration;
import com.solarsaas.model.Project;
import com.solarsaas.model.ProjectBoundary;
import com.solarsaas.repository.ExclusionZoneRepository;
import com.solarsaas.repository.LayoutConfigurationRepository;
import com.solarsaas.repository.ProjectBoundaryRepository;
import com.solarsaas.repository.ProjectRepository;
import lombok.RequiredArgsConstructor;
import org.locationtech.jts.geom.*;
import org.locationtech.jts.io.geojson.GeoJsonReader;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DxfExportService {

    private final ProjectRepository projectRepository;
    private final ProjectBoundaryRepository projectBoundaryRepository;
    private final ExclusionZoneRepository exclusionZoneRepository;
    private final LayoutConfigurationRepository layoutConfigurationRepository;
    private final ObjectMapper objectMapper;

    @Transactional(readOnly = true)
    public byte[] generateDxf(UUID projectId) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new IllegalArgumentException("Project not found with ID: " + projectId));

        ProjectBoundary boundary = projectBoundaryRepository.findByProjectId(projectId)
                .orElseThrow(() -> new IllegalArgumentException("Project spatial boundary not found."));

        if (boundary.getBoundaryGeom() == null || boundary.getBoundaryGeom().isEmpty()) {
            throw new IllegalArgumentException("Project boundary geometry is invalid or empty.");
        }

        Geometry boundaryGeom = boundary.getBoundaryGeom();
        Coordinate centroid = boundaryGeom.getCentroid().getCoordinate();
        double cLon = centroid.x;
        double cLat = centroid.y;

        double avgLatRad = Math.toRadians(cLat);
        double metersPerDegLat = 111132.92 - 559.82 * Math.cos(2 * avgLatRad) + 1.175 * Math.cos(4 * avgLatRad);
        double metersPerDegLon = 111412.84 * Math.cos(avgLatRad) - 93.5 * Math.cos(3 * avgLatRad);

        List<ExclusionZone> exclusions = exclusionZoneRepository.findByProjectId(projectId);

        LayoutConfiguration activeLayout = layoutConfigurationRepository
                .findFirstByProjectIdOrderByCreatedAtDesc(projectId)
                .orElse(null);

        StringBuilder sb = new StringBuilder();

        // 1. DXF Header
        sb.append("0\nSECTION\n2\nHEADER\n0\nENDSEC\n");

        // 2. DXF Tables (Layers Definition)
        sb.append("0\nSECTION\n2\nTABLES\n");
        sb.append("0\nTABLE\n2\nLAYER\n70\n3\n");

        // Layer: BOUNDARY (Color 3 - Green)
        sb.append("0\nLAYER\n2\nBOUNDARY\n70\n0\n62\n3\n6\nCONTINUOUS\n");

        // Layer: EXCLUSIONS (Color 1 - Red)
        sb.append("0\nLAYER\n2\nEXCLUSIONS\n70\n0\n62\n1\n6\nCONTINUOUS\n");

        // Layer: PV_TABLES (Color 4 - Cyan)
        sb.append("0\nLAYER\n2\nPV_TABLES\n70\n0\n62\n4\n6\nCONTINUOUS\n");

        sb.append("0\nENDTAB\n0\nENDSEC\n");

        // 3. DXF Entities Section
        sb.append("0\nSECTION\n2\nENTITIES\n");

        // Write Boundary Geometry
        writeGeometryToDxf(sb, boundaryGeom, "BOUNDARY", cLon, cLat, metersPerDegLon, metersPerDegLat);

        // Write Exclusion Zone Geometries
        if (exclusions != null) {
            for (ExclusionZone ez : exclusions) {
                if (ez != null && ez.getGeom() != null && !ez.getGeom().isEmpty()) {
                    writeGeometryToDxf(sb, ez.getGeom(), "EXCLUSIONS", cLon, cLat, metersPerDegLon, metersPerDegLat);
                }
            }
        }

        // Write PV Table Geometries from Active Layout
        if (activeLayout != null && activeLayout.getLayoutGeoJson() != null && !activeLayout.getLayoutGeoJson().isBlank()) {
            try {
                JsonNode root = objectMapper.readTree(activeLayout.getLayoutGeoJson());
                JsonNode features = root.get("features");
                if (features != null && features.isArray()) {
                    GeoJsonReader reader = new GeoJsonReader();
                    for (JsonNode feature : features) {
                        JsonNode geomNode = feature.get("geometry");
                        if (geomNode != null) {
                            Geometry tableGeom = reader.read(geomNode.toString());
                            writeGeometryToDxf(sb, tableGeom, "PV_TABLES", cLon, cLat, metersPerDegLon, metersPerDegLat);
                        }
                    }
                }
            } catch (Exception e) {
                // Log exception if parsing encounters non-fatal error
            }
        }

        sb.append("0\nENDSEC\n0\nEOF\n");

        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    private void writeGeometryToDxf(StringBuilder sb, Geometry geom, String layerName, double cLon, double cLat, double metersPerDegLon, double metersPerDegLat) {
        if (geom == null || geom.isEmpty()) return;

        if (geom instanceof Polygon poly) {
            writeRingToDxf(sb, poly.getExteriorRing(), layerName, cLon, cLat, metersPerDegLon, metersPerDegLat);
            for (int i = 0; i < poly.getNumInteriorRing(); i++) {
                writeRingToDxf(sb, poly.getInteriorRingN(i), layerName, cLon, cLat, metersPerDegLon, metersPerDegLat);
            }
        } else if (geom instanceof MultiPolygon mp) {
            for (int i = 0; i < mp.getNumGeometries(); i++) {
                writeGeometryToDxf(sb, mp.getGeometryN(i), layerName, cLon, cLat, metersPerDegLon, metersPerDegLat);
            }
        } else if (geom instanceof GeometryCollection gc) {
            for (int i = 0; i < gc.getNumGeometries(); i++) {
                writeGeometryToDxf(sb, gc.getGeometryN(i), layerName, cLon, cLat, metersPerDegLon, metersPerDegLat);
            }
        } else if (geom instanceof LineString ls) {
            writeRingToDxf(sb, ls, layerName, cLon, cLat, metersPerDegLon, metersPerDegLat);
        }
    }

    private void writeRingToDxf(StringBuilder sb, LineString ring, String layerName, double cLon, double cLat, double metersPerDegLon, double metersPerDegLat) {
        Coordinate[] coords = ring.getCoordinates();
        if (coords == null || coords.length < 2) return;

        int vertexCount = coords.length;
        boolean isClosed = coords[0].equals2D(coords[coords.length - 1]);
        if (isClosed && coords.length > 2) {
            vertexCount = coords.length - 1;
        }

        sb.append("0\nLWPOLYLINE\n");
        sb.append("8\n").append(layerName).append("\n");
        sb.append("90\n").append(vertexCount).append("\n");
        sb.append("70\n1\n");
        sb.append("38\n0.0\n");

        for (int i = 0; i < vertexCount; i++) {
            double x = (coords[i].x - cLon) * metersPerDegLon;
            double y = (coords[i].y - cLat) * metersPerDegLat;
            sb.append("10\n").append(String.format(Locale.US, "%.4f", x)).append("\n");
            sb.append("20\n").append(String.format(Locale.US, "%.4f", y)).append("\n");
        }
    }
}
