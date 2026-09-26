package com.solarsaas.spatial;

import com.solarsaas.entity.ExclusionZone;
import com.solarsaas.model.LayoutConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.locationtech.jts.geom.*;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public class ExclusionZoneClippingTest {

    private SolarLayoutEngine layoutEngine;
    private GeometryFactory geometryFactory;

    @BeforeEach
    void setUp() {
        layoutEngine = new SolarLayoutEngine();
        geometryFactory = new GeometryFactory();
    }

    private Polygon createRectangle(double centerLon, double centerLat, double widthMeters, double heightMeters) {
        double avgLatRad = Math.toRadians(centerLat);
        double metersPerDegLat = 111132.92 - 559.82 * Math.cos(2 * avgLatRad) + 1.175 * Math.cos(4 * avgLatRad);
        double metersPerDegLon = 111412.84 * Math.cos(avgLatRad) - 93.5 * Math.cos(3 * avgLatRad);

        double halfWidthDeg = (widthMeters / 2.0) / metersPerDegLon;
        double halfHeightDeg = (heightMeters / 2.0) / metersPerDegLat;

        Coordinate[] coords = new Coordinate[]{
                new Coordinate(centerLon - halfWidthDeg, centerLat - halfHeightDeg),
                new Coordinate(centerLon + halfWidthDeg, centerLat - halfHeightDeg),
                new Coordinate(centerLon + halfWidthDeg, centerLat + halfHeightDeg),
                new Coordinate(centerLon - halfWidthDeg, centerLat + halfHeightDeg),
                new Coordinate(centerLon - halfWidthDeg, centerLat - halfHeightDeg)
        };
        return geometryFactory.createPolygon(coords);
    }

    private Geometry computeBufferedExclusionInGeo(Polygon exclusionGeom, double setbackM, Coordinate siteCentroid) {
        double cLon = siteCentroid.x;
        double cLat = siteCentroid.y;
        double avgLatRad = Math.toRadians(cLat);
        double metersPerDegLat = 111132.92 - 559.82 * Math.cos(2 * avgLatRad) + 1.175 * Math.cos(4 * avgLatRad);
        double metersPerDegLon = 111412.84 * Math.cos(avgLatRad) - 93.5 * Math.cos(3 * avgLatRad);

        Coordinate[] orig = exclusionGeom.getCoordinates();
        Coordinate[] trans = new Coordinate[orig.length];
        for (int i = 0; i < orig.length; i++) {
            trans[i] = new Coordinate(
                    (orig[i].x - cLon) * metersPerDegLon,
                    (orig[i].y - cLat) * metersPerDegLat
            );
        }
        Polygon metricPoly = geometryFactory.createPolygon(trans);
        Geometry bufferedMetric = metricPoly.buffer(setbackM);

        return transformToGeo(bufferedMetric, cLon, cLat, metersPerDegLon, metersPerDegLat);
    }

    private Geometry transformToGeo(Geometry geom, double cLon, double cLat, double metersPerDegLon, double metersPerDegLat) {
        if (geom instanceof Polygon poly) {
            Coordinate[] origShell = poly.getExteriorRing().getCoordinates();
            Coordinate[] transShell = new Coordinate[origShell.length];
            for (int i = 0; i < origShell.length; i++) {
                double lon = cLon + (origShell[i].x / metersPerDegLon);
                double lat = cLat + (origShell[i].y / metersPerDegLat);
                transShell[i] = new Coordinate(lon, lat);
            }
            LinearRing shell = geometryFactory.createLinearRing(transShell);
            return geometryFactory.createPolygon(shell);
        }
        return geom;
    }

    @Test
    void exclusionZoneClipping_OmitsAllTablesFallingPartiallyOrEntirelyWithinExclusionBuffer() {
        // 1. Synthetic 120m x 120m square site boundary
        Polygon squareBoundary = createRectangle(0.0, 0.0, 120.0, 120.0);

        LayoutConfiguration config = LayoutConfiguration.builder()
                .moduleWattage(550.0)
                .moduleWidthM(1.134)
                .moduleLengthM(2.278)
                .modulesPerRow(18) // tableLength = 18 * 1.134 = 20.412m
                .stringsOrRowsHigh(2) // tableWidth = 2 * 2.278 * cos(15) = 4.40m
                .tiltAngleDeg(15.0)
                .pitchM(7.0)
                .tableGapM(0.5)
                .setbackM(5.0)
                .build();

        // 2. Generate baseline layout WITHOUT exclusion
        SolarLayoutEngine.LayoutResult baselineResult = layoutEngine.generateLayout(squareBoundary, config, 14400.0);
        assertNotNull(baselineResult);
        int baselineTableCount = baselineResult.getTotalTables();
        assertTrue(baselineTableCount > 0, "Baseline layout must place tables");

        // 3. Define internal rectangular exclusion zone: 30m x 25m at the center with a 3m setback buffer
        double ezSetback = 3.0;
        Polygon exclusionGeom = createRectangle(0.0, 0.0, 30.0, 25.0);

        ExclusionZone exclusionZone = ExclusionZone.builder()
                .id(UUID.randomUUID())
                .name("Internal Wetland")
                .type("WETLAND")
                .geom(exclusionGeom)
                .setbackM(ezSetback)
                .build();

        // 4. Generate layout WITH exclusion zone
        SolarLayoutEngine.LayoutResult exclusionResult = layoutEngine.generateLayout(
                squareBoundary, config, 14400.0, List.of(exclusionZone)
        );
        assertNotNull(exclusionResult);
        int exclusionTableCount = exclusionResult.getTotalTables();

        // Assert: total placed table count with exclusion is strictly less than placement without exclusion
        assertTrue(exclusionTableCount < baselineTableCount,
                "Total placed table count with exclusion (" + exclusionTableCount +
                        ") must be strictly less than placement without exclusion (" + baselineTableCount + ")");

        // 5. Construct buffered exclusion geometry in geo coordinates using the same metric buffering as the engine
        Geometry bufferedExclusionGeom = computeBufferedExclusionInGeo(
                exclusionGeom, ezSetback, squareBoundary.getCentroid().getCoordinate()
        );

        // Verify that baseline layout had tables that intersect the buffered exclusion zone
        long baselineTablesIntersectingExclusion = baselineResult.getTablePolygonsGeom().stream()
                .filter(table -> table.intersects(bufferedExclusionGeom) && table.intersection(bufferedExclusionGeom).getArea() > 1e-12)
                .count();
        assertTrue(baselineTablesIntersectingExclusion > 0,
                "Baseline layout must contain tables in the exclusion zone area to validate clipping omission");

        // 6. Verify that tables falling entirely or partially within the exclusion buffer are completely omitted
        for (Polygon table : exclusionResult.getTablePolygonsGeom()) {
            Geometry intersection = table.intersection(bufferedExclusionGeom);
            // Neither partial nor complete overlap is permitted
            assertTrue(intersection.isEmpty() || intersection.getArea() < 1e-9,
                    "No generated table may fall partially or entirely inside the buffered exclusion zone");
            assertFalse(bufferedExclusionGeom.contains(table),
                    "No table may be contained within the buffered exclusion zone");
            assertFalse(bufferedExclusionGeom.covers(table),
                    "No table may be covered by the buffered exclusion zone");
        }
    }

    @Test
    void exclusionZoneClipping_MultipleExclusionZones_FurtherReducesTablesAndOmitsFromAllZones() {
        Polygon squareBoundary = createRectangle(0.0, 0.0, 150.0, 150.0);

        LayoutConfiguration config = LayoutConfiguration.builder()
                .moduleWattage(550.0)
                .moduleWidthM(1.134)
                .moduleLengthM(2.278)
                .modulesPerRow(16)
                .stringsOrRowsHigh(2)
                .tiltAngleDeg(15.0)
                .pitchM(6.5)
                .tableGapM(0.5)
                .setbackM(5.0)
                .build();

        SolarLayoutEngine.LayoutResult baselineResult = layoutEngine.generateLayout(squareBoundary, config, 22500.0);

        // Zone 1: North rectangle
        Polygon northGeom = createRectangle(0.0, 0.0002, 25.0, 20.0);
        ExclusionZone northZone = ExclusionZone.builder()
                .id(UUID.randomUUID())
                .name("North Zone")
                .type("BUILDING")
                .geom(northGeom)
                .setbackM(2.0)
                .build();

        // Zone 2: South rectangle
        Polygon southGeom = createRectangle(0.0, -0.0002, 25.0, 20.0);
        ExclusionZone southZone = ExclusionZone.builder()
                .id(UUID.randomUUID())
                .name("South Zone")
                .type("ROCK_OUTCROP")
                .geom(southGeom)
                .setbackM(2.0)
                .build();

        SolarLayoutEngine.LayoutResult singleZoneResult = layoutEngine.generateLayout(squareBoundary, config, 22500.0, List.of(northZone));
        SolarLayoutEngine.LayoutResult dualZoneResult = layoutEngine.generateLayout(squareBoundary, config, 22500.0, List.of(northZone, southZone));

        assertTrue(singleZoneResult.getTotalTables() < baselineResult.getTotalTables());
        assertTrue(dualZoneResult.getTotalTables() < singleZoneResult.getTotalTables());

        Geometry northBuffered = computeBufferedExclusionInGeo(northGeom, 2.0, squareBoundary.getCentroid().getCoordinate());
        Geometry southBuffered = computeBufferedExclusionInGeo(southGeom, 2.0, squareBoundary.getCentroid().getCoordinate());

        for (Polygon table : dualZoneResult.getTablePolygonsGeom()) {
            Geometry northInter = table.intersection(northBuffered);
            assertTrue(northInter.isEmpty() || northInter.getArea() < 1e-9,
                    "Table must not fall partially or entirely within north exclusion buffer");

            Geometry southInter = table.intersection(southBuffered);
            assertTrue(southInter.isEmpty() || southInter.getArea() < 1e-9,
                    "Table must not fall partially or entirely within south exclusion buffer");
        }
    }

    @Test
    void exclusionZoneClipping_WhenExclusionCoversEntireBuildableArea_ThrowsException() {
        Polygon squareBoundary = createRectangle(0.0, 0.0, 50.0, 50.0);

        // Exclusion covering entire 50m x 50m area
        Polygon hugeExclusionGeom = createRectangle(0.0, 0.0, 60.0, 60.0);
        ExclusionZone hugeZone = ExclusionZone.builder()
                .id(UUID.randomUUID())
                .name("Huge Zone")
                .type("PROTECTED")
                .geom(hugeExclusionGeom)
                .setbackM(1.0)
                .build();

        LayoutConfiguration config = LayoutConfiguration.builder()
                .setbackM(2.0)
                .build();

        assertThrows(IllegalArgumentException.class, () ->
                layoutEngine.generateLayout(squareBoundary, config, 2500.0, List.of(hugeZone))
        );
    }
}
