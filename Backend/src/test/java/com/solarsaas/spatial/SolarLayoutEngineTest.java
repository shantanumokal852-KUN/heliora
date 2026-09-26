package com.solarsaas.spatial;

import com.solarsaas.entity.ExclusionZone;
import com.solarsaas.model.LayoutConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.Geometry;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.Polygon;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

public class SolarLayoutEngineTest {

    private SolarLayoutEngine layoutEngine;
    private GeometryFactory geometryFactory;

    @BeforeEach
    void setUp() {
        layoutEngine = new SolarLayoutEngine();
        geometryFactory = new GeometryFactory();
    }

    private Polygon createSquareBoundary(double centerLon, double centerLat, double sideMeters) {
        double avgLatRad = Math.toRadians(centerLat);
        double metersPerDegLat = 111132.92 - 559.82 * Math.cos(2 * avgLatRad) + 1.175 * Math.cos(4 * avgLatRad);
        double metersPerDegLon = 111412.84 * Math.cos(avgLatRad) - 93.5 * Math.cos(3 * avgLatRad);

        double halfWidthDeg = (sideMeters / 2.0) / metersPerDegLon;
        double halfHeightDeg = (sideMeters / 2.0) / metersPerDegLat;

        Coordinate[] coords = new Coordinate[]{
                new Coordinate(centerLon - halfWidthDeg, centerLat - halfHeightDeg),
                new Coordinate(centerLon + halfWidthDeg, centerLat - halfHeightDeg),
                new Coordinate(centerLon + halfWidthDeg, centerLat + halfHeightDeg),
                new Coordinate(centerLon - halfWidthDeg, centerLat + halfHeightDeg),
                new Coordinate(centerLon - halfWidthDeg, centerLat - halfHeightDeg)
        };
        return geometryFactory.createPolygon(coords);
    }

    @Test
    void lineSweep_GeneratesExpectedRowCount_OnSynthetic100mSquareBoundary() {
        // Synthetic 100m x 100m square boundary centered at (0.0, 0.0)
        Polygon squareBoundary = createSquareBoundary(0.0, 0.0, 100.0);

        double setback = 5.0;
        double pitch = 10.0;
        double tiltDeg = 0.0;
        int stringsHigh = 2;
        double moduleLength = 2.0;
        double moduleWidth = 1.0;
        int modulesPerRow = 20;

        LayoutConfiguration config = LayoutConfiguration.builder()
                .moduleWattage(500.0)
                .moduleWidthM(moduleWidth)
                .moduleLengthM(moduleLength)
                .modulesPerRow(modulesPerRow)
                .stringsOrRowsHigh(stringsHigh)
                .tiltAngleDeg(tiltDeg)
                .pitchM(pitch)
                .tableGapM(1.0)
                .setbackM(setback)
                .build();

        // Analytical line-sweep row expectation:
        // Table width = 2 * 2.0 * cos(0) = 4.0m
        // Buildable area: 100m - (2 * 5.0m setback) = 90.0m (-45.0m to +45.0m)
        // Sweep starts at minY + tableWidth / 2 = -45.0 + 2.0 = -43.0m
        // Sweep ends at maxY - tableWidth / 2 = 45.0 - 2.0 = 43.0m
        // y values: -43.0, -33.0, -23.0, -13.0, -3.0, 7.0, 17.0, 27.0, 37.0 -> 9 rows
        double tableWidthM = stringsHigh * moduleLength * Math.cos(Math.toRadians(tiltDeg));
        double buildableHeight = 100.0 - (2 * setback);
        double firstRowY = -buildableHeight / 2.0 + (tableWidthM / 2.0);
        double lastRowY = buildableHeight / 2.0 - (tableWidthM / 2.0);
        int expectedRowCount = (int) Math.floor((lastRowY - firstRowY) / pitch) + 1;
        assertEquals(9, expectedRowCount);

        SolarLayoutEngine.LayoutResult result = layoutEngine.generateLayout(squareBoundary, config, 10000.0);

        assertNotNull(result);
        assertTrue(result.getTotalTables() > 0, "Layout should place tables");

        // Group placed tables by row Y coordinate
        Set<Long> uniqueRows = result.getTablePolygonsGeom().stream()
                .map(p -> Math.round(p.getCentroid().getY() * 1_000_000))
                .collect(Collectors.toSet());

        assertEquals(expectedRowCount, uniqueRows.size(), "Generated row count should match expected line-sweep count");
        // Each 90m row fits: (-45..-25), (-24..-4), (-3..17), (18..38) -> 4 tables per row
        assertEquals(36, result.getTotalTables(), "Expected 4 tables per row across 9 rows = 36 total tables");
    }

    @Test
    void pitchAndSetbackSpacingConstraints_AreRespectedBetweenGeneratedTables() {
        Polygon squareBoundary = createSquareBoundary(0.0, 0.0, 100.0);

        double setback = 5.0;
        double pitch = 8.0;
        double tableGap = 1.0;

        LayoutConfiguration config = LayoutConfiguration.builder()
                .moduleWattage(550.0)
                .moduleWidthM(1.134)
                .moduleLengthM(2.278)
                .modulesPerRow(20)
                .stringsOrRowsHigh(2)
                .tiltAngleDeg(15.0)
                .pitchM(pitch)
                .tableGapM(tableGap)
                .setbackM(setback)
                .build();

        SolarLayoutEngine.LayoutResult result = layoutEngine.generateLayout(squareBoundary, config, 10000.0);
        List<Polygon> tables = result.getTablePolygonsGeom();
        assertFalse(tables.isEmpty(), "Layout should place tables");

        double avgLatRad = Math.toRadians(0.0);
        double metersPerDegLat = 111132.92 - 559.82 * Math.cos(2 * avgLatRad) + 1.175 * Math.cos(4 * avgLatRad);
        double metersPerDegLon = 111412.84 * Math.cos(avgLatRad) - 93.5 * Math.cos(3 * avgLatRad);

        // 1. Setback verification: every vertex of placed tables must be within the setback bounds [-45, 45]
        for (Polygon table : tables) {
            Coordinate[] coords = table.getCoordinates();
            for (Coordinate c : coords) {
                double metricX = c.x * metersPerDegLon;
                double metricY = c.y * metersPerDegLat;
                assertTrue(metricX >= -50.0 + setback - 1e-3 && metricX <= 50.0 - setback + 1e-3,
                        "Table X coordinate violates setback constraint: " + metricX);
                assertTrue(metricY >= -50.0 + setback - 1e-3 && metricY <= 50.0 - setback + 1e-3,
                        "Table Y coordinate violates setback constraint: " + metricY);
            }
        }

        // 2. Pitch verification: consecutive rows must be spaced by pitchM
        Map<Long, List<Polygon>> rowsByY = tables.stream()
                .collect(Collectors.groupingBy(p -> Math.round(p.getCentroid().getY() * 100_000_000L)));

        List<Double> sortedRowY = rowsByY.keySet().stream()
                .sorted()
                .map(yKey -> yKey / 100_000_000.0)
                .toList();

        assertTrue(sortedRowY.size() > 1, "Should have multiple rows");
        for (int i = 0; i < sortedRowY.size() - 1; i++) {
            double deltaYDeg = sortedRowY.get(i + 1) - sortedRowY.get(i);
            double deltaYMeters = deltaYDeg * metersPerDegLat;
            assertEquals(pitch, deltaYMeters, 1e-2, "Spacing between consecutive row centers must equal pitchM");
        }

        // 3. Table gap verification: within each row, spacing between tables must equal tableGap
        for (List<Polygon> rowTables : rowsByY.values()) {
            List<Polygon> sortedRow = rowTables.stream()
                    .sorted(Comparator.comparingDouble(p -> p.getEnvelopeInternal().getMinX()))
                    .toList();
            for (int j = 0; j < sortedRow.size() - 1; j++) {
                double maxXCurr = sortedRow.get(j).getEnvelopeInternal().getMaxX();
                double minXNext = sortedRow.get(j + 1).getEnvelopeInternal().getMinX();
                double gapMeters = (minXNext - maxXCurr) * metersPerDegLon;
                assertEquals(tableGap, gapMeters, 1e-2, "Gap between consecutive tables in a row must equal tableGapM");
            }
        }
    }

    @Test
    void boundaryClipping_NoGeneratedTableIntersectsOrLiesOutsideBoundary() {
        Coordinate[] polyCoords = new Coordinate[]{
                new Coordinate(73.000, 18.700),
                new Coordinate(73.004, 18.701),
                new Coordinate(73.005, 18.704),
                new Coordinate(73.003, 18.705),
                new Coordinate(73.000, 18.703),
                new Coordinate(73.000, 18.700)
        };
        Polygon irregularBoundary = geometryFactory.createPolygon(polyCoords);

        LayoutConfiguration config = LayoutConfiguration.builder()
                .moduleWattage(550.0)
                .moduleWidthM(1.134)
                .moduleLengthM(2.278)
                .modulesPerRow(20)
                .stringsOrRowsHigh(2)
                .tiltAngleDeg(15.0)
                .pitchM(6.0)
                .tableGapM(0.5)
                .setbackM(5.0)
                .build();

        SolarLayoutEngine.LayoutResult result = layoutEngine.generateLayout(irregularBoundary, config, 200000.0);
        List<Polygon> tables = result.getTablePolygonsGeom();

        assertFalse(tables.isEmpty(), "Layout should place tables in the irregular boundary");

        for (Polygon table : tables) {
            // Boundary must fully cover the table
            assertTrue(irregularBoundary.covers(table), "Site boundary must completely cover every generated table");

            // No part of table may lie outside the boundary
            Geometry outsidePart = table.difference(irregularBoundary);
            assertTrue(outsidePart.isEmpty() || outsidePart.getArea() < 1e-9,
                    "No generated PV table may lie outside the site boundary polygon");

            // Exterior ring must not intersect interior of any table
            Geometry lineIntersection = table.intersection(irregularBoundary.getExteriorRing());
            assertTrue(lineIntersection.isEmpty() || lineIntersection.getDimension() < 2,
                    "Site boundary exterior line must not intersect table interior");
        }
    }

    @Test
    void generateLayout_WithValidPolygon_PlacesSolarTablesAndComputesMetrics() {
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
                .setbackM(500.0)
                .build();

        assertThrows(IllegalArgumentException.class, () -> {
            layoutEngine.generateLayout(smallBoundary, config, 100.0);
        });
    }

    @Test
    void generateLayout_WithNullOrEmptyBoundary_ThrowsException() {
        LayoutConfiguration config = LayoutConfiguration.builder().build();

        assertThrows(IllegalArgumentException.class, () -> layoutEngine.generateLayout(null, config, 100.0));

        Polygon emptyPoly = geometryFactory.createPolygon();
        assertThrows(IllegalArgumentException.class, () -> layoutEngine.generateLayout(emptyPoly, config, 100.0));
    }
}
