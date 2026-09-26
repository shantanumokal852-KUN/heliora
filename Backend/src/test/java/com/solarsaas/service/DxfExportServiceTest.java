package com.solarsaas.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.solarsaas.entity.ExclusionZone;
import com.solarsaas.model.LayoutConfiguration;
import com.solarsaas.model.Project;
import com.solarsaas.model.ProjectBoundary;
import com.solarsaas.repository.ExclusionZoneRepository;
import com.solarsaas.repository.LayoutConfigurationRepository;
import com.solarsaas.repository.ProjectBoundaryRepository;
import com.solarsaas.repository.ProjectRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.Polygon;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class DxfExportServiceTest {

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private ProjectBoundaryRepository projectBoundaryRepository;

    @Mock
    private ExclusionZoneRepository exclusionZoneRepository;

    @Mock
    private LayoutConfigurationRepository layoutConfigurationRepository;

    @Spy
    private ObjectMapper objectMapper = new ObjectMapper();

    @InjectMocks
    private DxfExportService dxfExportService;

    private GeometryFactory geometryFactory;
    private UUID projectId;
    private Project project;
    private Polygon boundaryGeom;
    private ProjectBoundary boundary;
    private ExclusionZone exclusionZone;
    private LayoutConfiguration activeLayout;

    @BeforeEach
    void setUp() {
        geometryFactory = new GeometryFactory();
        projectId = UUID.randomUUID();

        project = Project.builder()
                .id(projectId)
                .name("Solar Park Alpha")
                .status("DRAFT")
                .build();

        Coordinate[] boundaryCoords = new Coordinate[]{
                new Coordinate(73.000, 18.700),
                new Coordinate(73.005, 18.700),
                new Coordinate(73.005, 18.705),
                new Coordinate(73.000, 18.705),
                new Coordinate(73.000, 18.700)
        };
        boundaryGeom = geometryFactory.createPolygon(boundaryCoords);

        boundary = ProjectBoundary.builder()
                .id(UUID.randomUUID())
                .project(project)
                .usableAreaSqm(250000.0)
                .boundaryGeom(boundaryGeom)
                .build();

        Coordinate[] exCoords = new Coordinate[]{
                new Coordinate(73.002, 18.702),
                new Coordinate(73.003, 18.702),
                new Coordinate(73.003, 18.703),
                new Coordinate(73.002, 18.703),
                new Coordinate(73.002, 18.702)
        };
        Polygon exPoly = geometryFactory.createPolygon(exCoords);

        exclusionZone = ExclusionZone.builder()
                .id(UUID.randomUUID())
                .project(project)
                .name("Central Lake")
                .type("WATER")
                .geom(exPoly)
                .setbackM(2.0)
                .build();

        String sampleGeoJson = "{\"type\":\"FeatureCollection\",\"features\":[" +
                "{\"type\":\"Feature\",\"properties\":{\"tableIndex\":1,\"modules\":56,\"capacityKw\":30.8}," +
                "\"geometry\":{\"type\":\"Polygon\",\"coordinates\":[[[73.001,18.701],[73.0015,18.701],[73.0015,18.7013],[73.001,18.7013],[73.001,18.701]]]}}" +
                "]}";

        activeLayout = LayoutConfiguration.builder()
                .id(UUID.randomUUID())
                .project(project)
                .name("Layout Alpha")
                .layoutGeoJson(sampleGeoJson)
                .totalTables(1)
                .totalModules(56)
                .build();
    }

    @Test
    void generateDxf_WithValidProject_ProducesNonEmptyDxfWithStandardSectionsAndLayers() {
        when(projectRepository.findById(projectId)).thenReturn(Optional.of(project));
        when(projectBoundaryRepository.findByProjectId(projectId)).thenReturn(Optional.of(boundary));
        when(exclusionZoneRepository.findByProjectId(projectId)).thenReturn(List.of(exclusionZone));
        when(layoutConfigurationRepository.findFirstByProjectIdOrderByCreatedAtDesc(projectId)).thenReturn(Optional.of(activeLayout));

        // 1. Verify generateDxf produces non-null, non-empty byte arrays
        byte[] dxfBytes = dxfExportService.generateDxf(projectId);
        assertNotNull(dxfBytes, "Generated DXF byte array must not be null");
        assertTrue(dxfBytes.length > 0, "Generated DXF byte array must not be empty");

        String dxfContent = new String(dxfBytes, StandardCharsets.UTF_8);

        // 2. Standard DXF sections
        assertTrue(dxfContent.contains("SECTION"), "DXF content must contain SECTION");
        assertTrue(dxfContent.contains("HEADER"), "DXF content must contain HEADER");
        assertTrue(dxfContent.contains("TABLES"), "DXF content must contain TABLES");
        assertTrue(dxfContent.contains("ENTITIES"), "DXF content must contain ENTITIES");
        assertTrue(dxfContent.contains("EOF"), "DXF content must contain EOF");

        // 3. Layer names
        assertTrue(dxfContent.contains("BOUNDARY"), "DXF content must contain BOUNDARY layer");
        assertTrue(dxfContent.contains("EXCLUSIONS"), "DXF content must contain EXCLUSIONS layer");
        assertTrue(dxfContent.contains("PV_TABLES"), "DXF content must contain PV_TABLES layer");

        // 4. Polyline / LWPolyline coordinate definitions
        assertTrue(dxfContent.contains("LWPOLYLINE") || dxfContent.contains("POLYLINE"),
                "DXF content must contain LWPOLYLINE or POLYLINE definitions");
        assertTrue(dxfContent.contains("10\n"), "DXF content must contain group code 10 (X coordinate)");
        assertTrue(dxfContent.contains("20\n"), "DXF content must contain group code 20 (Y coordinate)");
    }

    @Test
    void generateDxf_WhenProjectNotFound_ThrowsIllegalArgumentException() {
        when(projectRepository.findById(projectId)).thenReturn(Optional.empty());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                dxfExportService.generateDxf(projectId)
        );
        assertTrue(ex.getMessage().contains("Project not found with ID"));
    }

    @Test
    void generateDxf_WhenBoundaryNotFound_ThrowsIllegalArgumentException() {
        when(projectRepository.findById(projectId)).thenReturn(Optional.of(project));
        when(projectBoundaryRepository.findByProjectId(projectId)).thenReturn(Optional.empty());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                dxfExportService.generateDxf(projectId)
        );
        assertTrue(ex.getMessage().contains("Project spatial boundary not found"));
    }

    @Test
    void generateDxf_WhenBoundaryGeomIsEmpty_ThrowsIllegalArgumentException() {
        ProjectBoundary emptyBoundary = ProjectBoundary.builder()
                .id(UUID.randomUUID())
                .project(project)
                .usableAreaSqm(0.0)
                .boundaryGeom(geometryFactory.createPolygon())
                .build();

        when(projectRepository.findById(projectId)).thenReturn(Optional.of(project));
        when(projectBoundaryRepository.findByProjectId(projectId)).thenReturn(Optional.of(emptyBoundary));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                dxfExportService.generateDxf(projectId)
        );
        assertTrue(ex.getMessage().contains("Project boundary geometry is invalid or empty"));
    }

    @Test
    void generateDxf_WithoutExclusionsOrLayout_GeneratesValidDxfContainingBoundary() {
        when(projectRepository.findById(projectId)).thenReturn(Optional.of(project));
        when(projectBoundaryRepository.findByProjectId(projectId)).thenReturn(Optional.of(boundary));
        when(exclusionZoneRepository.findByProjectId(projectId)).thenReturn(List.of());
        when(layoutConfigurationRepository.findFirstByProjectIdOrderByCreatedAtDesc(projectId)).thenReturn(Optional.empty());

        byte[] dxfBytes = dxfExportService.generateDxf(projectId);
        assertNotNull(dxfBytes);
        assertTrue(dxfBytes.length > 0);

        String dxfContent = new String(dxfBytes, StandardCharsets.UTF_8);
        assertTrue(dxfContent.contains("SECTION"));
        assertTrue(dxfContent.contains("HEADER"));
        assertTrue(dxfContent.contains("TABLES"));
        assertTrue(dxfContent.contains("ENTITIES"));
        assertTrue(dxfContent.contains("EOF"));
        assertTrue(dxfContent.contains("BOUNDARY"));
        assertTrue(dxfContent.contains("LWPOLYLINE") || dxfContent.contains("POLYLINE"));
    }
}
