package com.solarsaas;

import com.solarsaas.entity.ExclusionZone;
import com.solarsaas.model.LayoutConfiguration;
import com.solarsaas.spatial.SolarLayoutEngine;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.Polygon;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class SolarLayoutEngineTest {

    private SolarLayoutEngine layoutEngine;
    private GeometryFactory geometryFactory;

    @BeforeEach
    void setUp() {
        layoutEngine = new SolarLayoutEngine();
        geometryFactory = new GeometryFactory();
    }

    @Test
    void generateLayout_WithValidPolygon_PlacesSolarTablesAndComputesMetrics() {
        // Create 200m x 200m approx polygon in lat/lon coordinates
        Coordinate[] coords = new Coordinate[]{
                new Coordinate(73.000, 18.700),
                new Coordinate(73.005, 18.700),
                new Coordinate(73.005, 18.705),
                new Coordinate(73.000, 18.705),
                new Coordinate(73.000, 18.700)
        };
        Polygon testBoundary = geometryFactory.createPolygon(coords);

        LayoutConfiguration config = LayoutConfiguration.builder()
                .moduleWattage(550.0)
                .moduleWidthM(1.134)
                .moduleLengthM(2.278)
                .modulesPerRow(28)
                .stringsOrRowsHigh(2)
                .tiltAngleDeg(15.0)
                .azimuthDeg(180.0)
                .pitchM(6.0)
                .tableGapM(0.5)
                .setbackM(5.0)
                .build();

        SolarLayoutEngine.LayoutResult result = layoutEngine.generateLayout(testBoundary, config, 250000.0);

        assertNotNull(result);
        assertTrue(result.getTotalTables() > 0, "Should generate positive number of tables");
        assertTrue(result.getTotalModules() > 0, "Should generate positive number of modules");
        assertTrue(result.getTotalCapacityMwp() > 0.0, "Total capacity should be positive MWp");
        assertTrue(result.getGroundCoverageRatio() > 0.0, "Ground Coverage Ratio should be positive");
        assertNotNull(result.getGeoJson());
        assertTrue(result.getGeoJson().contains("FeatureCollection"), "GeoJSON should contain FeatureCollection");
    }

    @Test
    void generateLayout_WithExclusionZone_ReducesTotalTables() {
        Coordinate[] coords = new Coordinate[]{
                new Coordinate(73.000, 18.700),
                new Coordinate(73.005, 18.700),
                new Coordinate(73.005, 18.705),
                new Coordinate(73.000, 18.705),
                new Coordinate(73.000, 18.700)
        };
        Polygon testBoundary = geometryFactory.createPolygon(coords);

        LayoutConfiguration config = LayoutConfiguration.builder()
                .moduleWattage(550.0)
                .moduleWidthM(1.134)
                .moduleLengthM(2.278)
                .modulesPerRow(28)
                .stringsOrRowsHigh(2)
                .tiltAngleDeg(15.0)
                .azimuthDeg(180.0)
                .pitchM(6.0)
                .tableGapM(0.5)
                .setbackM(5.0)
                .build();

        SolarLayoutEngine.LayoutResult baseResult = layoutEngine.generateLayout(testBoundary, config, 250000.0);

        // Exclusion zone in center of site
        Coordinate[] exCoords = new Coordinate[]{
                new Coordinate(73.002, 18.702),
                new Coordinate(73.004, 18.702),
                new Coordinate(73.004, 18.704),
                new Coordinate(73.002, 18.704),
                new Coordinate(73.002, 18.702)
        };
        Polygon exPoly = geometryFactory.createPolygon(exCoords);

        ExclusionZone exclusion = ExclusionZone.builder()
                .name("Central Lake")
                .type("WATER")
                .geom(exPoly)
                .setbackM(2.0)
                .build();

        SolarLayoutEngine.LayoutResult exclusionResult = layoutEngine.generateLayout(testBoundary, config, 250000.0, List.of(exclusion));

        assertNotNull(exclusionResult);
        assertTrue(exclusionResult.getTotalTables() < baseResult.getTotalTables(), "Tables should be reduced when exclusion zone is present");
    }

    @Test
    void generateLayout_WithExcessiveSetback_ThrowsException() {
        Coordinate[] coords = new Coordinate[]{
                new Coordinate(73.000, 18.700),
                new Coordinate(73.0001, 18.700),
                new Coordinate(73.0001, 18.7001),
                new Coordinate(73.000, 18.7001),
                new Coordinate(73.000, 18.700)
        };
        Polygon smallBoundary = geometryFactory.createPolygon(coords);

        LayoutConfiguration config = LayoutConfiguration.builder()
                .setbackM(500.0) // Setback larger than boundary size
                .build();

        assertThrows(IllegalArgumentException.class, () -> {
            layoutEngine.generateLayout(smallBoundary, config, 100.0);
        });
    }
}

