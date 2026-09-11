package com.solarsaas.spatial;

import com.solarsaas.entity.ExclusionZone;
import com.solarsaas.model.LayoutConfiguration;
import org.locationtech.jts.geom.*;
import org.locationtech.jts.io.geojson.GeoJsonWriter;
import org.locationtech.jts.operation.union.CascadedPolygonUnion;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class SolarLayoutEngine {

    private final GeometryFactory geometryFactory = new GeometryFactory();

    public static class LayoutResult {
        private final String geoJson;
        private final int totalTables;
        private final int totalModules;
        private final double totalCapacityMwp;
        private final double groundCoverageRatio;
        private final List<Polygon> tablePolygonsGeom;

        public LayoutResult(String geoJson, int totalTables, int totalModules, double totalCapacityMwp, double groundCoverageRatio, List<Polygon> tablePolygonsGeom) {
            this.geoJson = geoJson;
            this.totalTables = totalTables;
            this.totalModules = totalModules;
            this.totalCapacityMwp = totalCapacityMwp;
            this.groundCoverageRatio = groundCoverageRatio;
            this.tablePolygonsGeom = tablePolygonsGeom;
        }

        public String getGeoJson() {
            return geoJson;
        }

        public int getTotalTables() {
            return totalTables;
        }

        public int getTotalModules() {
            return totalModules;
        }

        public double getTotalCapacityMwp() {
            return totalCapacityMwp;
        }

        public double getGroundCoverageRatio() {
            return groundCoverageRatio;
        }

        public List<Polygon> getTablePolygonsGeom() {
            return tablePolygonsGeom;
        }
    }

    public LayoutResult generateLayout(Geometry boundaryGeom, LayoutConfiguration config, double siteAreaSqm) {
        return generateLayout(boundaryGeom, config, siteAreaSqm, null);
    }

    public LayoutResult generateLayout(Geometry boundaryGeom, LayoutConfiguration config, double siteAreaSqm, List<ExclusionZone> exclusions) {
        if (boundaryGeom == null || boundaryGeom.isEmpty()) {
            throw new IllegalArgumentException("Project boundary geometry is null or empty.");
        }

        // 1. Metric Conversion & Local Coordinate Setup around Centroid
        Coordinate centroid = boundaryGeom.getCentroid().getCoordinate();
        double cLon = centroid.x;
        double cLat = centroid.y;

        double avgLatRad = Math.toRadians(cLat);
        double metersPerDegLat = 111132.92 - 559.82 * Math.cos(2 * avgLatRad) + 1.175 * Math.cos(4 * avgLatRad);
        double metersPerDegLon = 111412.84 * Math.cos(avgLatRad) - 93.5 * Math.cos(3 * avgLatRad);

        Geometry metricBoundary = transformToMetric(boundaryGeom, cLon, cLat, metersPerDegLon, metersPerDegLat);

        // 2. Setback Buffering
        double setback = config.getSetbackM() != null ? config.getSetbackM() : 5.0;
        Geometry innerSetbackBoundary = metricBoundary.buffer(-setback);

        if (innerSetbackBoundary == null || innerSetbackBoundary.isEmpty() || innerSetbackBoundary.getArea() <= 0) {
            throw new IllegalArgumentException("Boundary is too small for the requested setback distance (" + setback + "m).");
        }

        // 3. Subtract Exclusion Zones with Buffer
        Geometry buildableArea = innerSetbackBoundary;
        if (exclusions != null && !exclusions.isEmpty()) {
            List<Geometry> bufferedExclusionList = new ArrayList<>();
            for (ExclusionZone ez : exclusions) {
                if (ez != null && ez.getGeom() != null && !ez.getGeom().isEmpty()) {
                    Geometry metricExclusion = transformToMetric(ez.getGeom(), cLon, cLat, metersPerDegLon, metersPerDegLat);
                    double ezSetback = ez.getSetbackM() != null ? ez.getSetbackM() : 2.0;
                    Geometry bufferedExclusion = metricExclusion.buffer(ezSetback);
                    if (bufferedExclusion != null && !bufferedExclusion.isEmpty()) {
                        bufferedExclusionList.add(bufferedExclusion);
                    }
                }
            }

            if (!bufferedExclusionList.isEmpty()) {
                Geometry unionExclusions = CascadedPolygonUnion.union(bufferedExclusionList);
                buildableArea = innerSetbackBoundary.difference(unionExclusions);
            }
        }

        if (buildableArea == null || buildableArea.isEmpty() || buildableArea.getArea() <= 0) {
            throw new IllegalArgumentException("Buildable area is empty after applying boundary setback and exclusion zone subtractions.");
        }

        // 4. Table Sizing
        double moduleWidth = config.getModuleWidthM() != null ? config.getModuleWidthM() : 1.134;
        double moduleLength = config.getModuleLengthM() != null ? config.getModuleLengthM() : 2.278;
        int modulesPerRow = config.getModulesPerRow() != null ? config.getModulesPerRow() : 28;
        int rowsHigh = config.getStringsOrRowsHigh() != null ? config.getStringsOrRowsHigh() : 2;
        double tiltDeg = config.getTiltAngleDeg() != null ? config.getTiltAngleDeg() : 15.0;
        double tableGap = config.getTableGapM() != null ? config.getTableGapM() : 0.5;
        double pitch = config.getPitchM() != null ? config.getPitchM() : 6.0;
        double moduleWattage = config.getModuleWattage() != null ? config.getModuleWattage() : 550.0;

        double tableLengthM = (modulesPerRow * moduleWidth);
        double tableWidthM = rowsHigh * moduleLength * Math.cos(Math.toRadians(tiltDeg));

        // 5. Grid Sweep Algorithm across buildableArea (Polygon or MultiPolygon)
        Envelope env = buildableArea.getEnvelopeInternal();
        double minX = env.getMinX();
        double maxX = env.getMaxX();
        double minY = env.getMinY();
        double maxY = env.getMaxY();

        List<Polygon> placedMetricTables = new ArrayList<>();
        List<Polygon> placedGeoTables = new ArrayList<>();

        for (double y = minY + (tableWidthM / 2.0); y <= maxY - (tableWidthM / 2.0); y += pitch) {
            Coordinate[] lineCoords = new Coordinate[]{
                    new Coordinate(minX - 50.0, y),
                    new Coordinate(maxX + 50.0, y)
            };
            LineString sweepLine = geometryFactory.createLineString(lineCoords);
            Geometry intersection = sweepLine.intersection(buildableArea);

            if (intersection.isEmpty()) continue;

            List<LineString> segments = extractLineStrings(intersection);
            for (LineString segment : segments) {
                Coordinate[] segCoords = segment.getCoordinates();
                if (segCoords.length < 2) continue;

                double segMinX = Math.min(segCoords[0].x, segCoords[segCoords.length - 1].x);
                double segMaxX = Math.max(segCoords[0].x, segCoords[segCoords.length - 1].x);

                for (double x = segMinX; x + tableLengthM <= segMaxX; x += (tableLengthM + tableGap)) {
                    Coordinate[] tableBox = new Coordinate[]{
                            new Coordinate(x, y - tableWidthM / 2.0),
                            new Coordinate(x + tableLengthM, y - tableWidthM / 2.0),
                            new Coordinate(x + tableLengthM, y + tableWidthM / 2.0),
                            new Coordinate(x, y + tableWidthM / 2.0),
                            new Coordinate(x, y - tableWidthM / 2.0)
                    };
                    Polygon tablePoly = geometryFactory.createPolygon(tableBox);

                    if (buildableArea.covers(tablePoly) || buildableArea.contains(tablePoly)) {
                        placedMetricTables.add(tablePoly);
                        Polygon geoPoly = transformToGeo(tablePoly, cLon, cLat, metersPerDegLon, metersPerDegLat);
                        placedGeoTables.add(geoPoly);
                    } else if (buildableArea.intersects(tablePoly)) {
                        Geometry areaInter = buildableArea.intersection(tablePoly);
                        if (areaInter.getArea() / tablePoly.getArea() >= 0.95) {
                            placedMetricTables.add(tablePoly);
                            Polygon geoPoly = transformToGeo(tablePoly, cLon, cLat, metersPerDegLon, metersPerDegLat);
                            placedGeoTables.add(geoPoly);
                        }
                    }
                }
            }
        }

        // 6. Compute Summary Metrics
        int totalTables = placedMetricTables.size();
        int modulesPerTable = modulesPerRow * rowsHigh;
        int totalModules = totalTables * modulesPerTable;
        double totalCapacityMwp = (totalModules * moduleWattage) / 1_000_000.0;
        double singleTableAreaSqm = tableLengthM * tableWidthM;
        double netBuildableAreaSqm = buildableArea.getArea();
        double groundCoverageRatio = netBuildableAreaSqm > 0 ? (totalTables * singleTableAreaSqm) / netBuildableAreaSqm : 0.0;

        // 7. Build GeoJSON FeatureCollection
        String geoJson = buildGeoJsonFeatureCollection(placedGeoTables, modulesPerTable, moduleWattage);

        return new LayoutResult(
                geoJson,
                totalTables,
                totalModules,
                totalCapacityMwp,
                groundCoverageRatio,
                placedGeoTables
        );
    }

    private Geometry transformToMetric(Geometry geom, double cLon, double cLat, double metersPerDegLon, double metersPerDegLat) {
        if (geom == null || geom.isEmpty()) {
            return geom;
        }
        if (geom instanceof Polygon poly) {
            return transformPolygonToMetric(poly, cLon, cLat, metersPerDegLon, metersPerDegLat);
        } else if (geom instanceof MultiPolygon mp) {
            Polygon[] polygons = new Polygon[mp.getNumGeometries()];
            for (int i = 0; i < mp.getNumGeometries(); i++) {
                polygons[i] = transformPolygonToMetric((Polygon) mp.getGeometryN(i), cLon, cLat, metersPerDegLon, metersPerDegLat);
            }
            return geometryFactory.createMultiPolygon(polygons);
        } else if (geom instanceof GeometryCollection gc) {
            List<Geometry> geoms = new ArrayList<>();
            for (int i = 0; i < gc.getNumGeometries(); i++) {
                geoms.add(transformToMetric(gc.getGeometryN(i), cLon, cLat, metersPerDegLon, metersPerDegLat));
            }
            return geometryFactory.buildGeometry(geoms);
        } else {
            Coordinate[] orig = geom.getCoordinates();
            Coordinate[] transformed = new Coordinate[orig.length];
            for (int i = 0; i < orig.length; i++) {
                double x = (orig[i].x - cLon) * metersPerDegLon;
                double y = (orig[i].y - cLat) * metersPerDegLat;
                transformed[i] = new Coordinate(x, y);
            }
            LinearRing shell = geometryFactory.createLinearRing(transformed);
            return geometryFactory.createPolygon(shell);
        }
    }

    private Polygon transformPolygonToMetric(Polygon poly, double cLon, double cLat, double metersPerDegLon, double metersPerDegLat) {
        Coordinate[] origShell = poly.getExteriorRing().getCoordinates();
        Coordinate[] transShell = new Coordinate[origShell.length];
        for (int i = 0; i < origShell.length; i++) {
            double x = (origShell[i].x - cLon) * metersPerDegLon;
            double y = (origShell[i].y - cLat) * metersPerDegLat;
            transShell[i] = new Coordinate(x, y);
        }
        LinearRing shell = geometryFactory.createLinearRing(transShell);

        LinearRing[] holes = new LinearRing[poly.getNumInteriorRing()];
        for (int k = 0; k < poly.getNumInteriorRing(); k++) {
            Coordinate[] origHole = poly.getInteriorRingN(k).getCoordinates();
            Coordinate[] transHole = new Coordinate[origHole.length];
            for (int i = 0; i < origHole.length; i++) {
                double x = (origHole[i].x - cLon) * metersPerDegLon;
                double y = (origHole[i].y - cLat) * metersPerDegLat;
                transHole[i] = new Coordinate(x, y);
            }
            holes[k] = geometryFactory.createLinearRing(transHole);
        }
        return geometryFactory.createPolygon(shell, holes);
    }

    private Polygon transformToGeo(Polygon poly, double cLon, double cLat, double metersPerDegLon, double metersPerDegLat) {
        Coordinate[] orig = poly.getCoordinates();
        Coordinate[] transformed = new Coordinate[orig.length];
        for (int i = 0; i < orig.length; i++) {
            double lon = cLon + (orig[i].x / metersPerDegLon);
            double lat = cLat + (orig[i].y / metersPerDegLat);
            transformed[i] = new Coordinate(lon, lat);
        }
        LinearRing shell = geometryFactory.createLinearRing(transformed);
        return geometryFactory.createPolygon(shell);
    }

    private List<LineString> extractLineStrings(Geometry geom) {
        List<LineString> list = new ArrayList<>();
        if (geom instanceof LineString ls) {
            list.add(ls);
        } else if (geom instanceof MultiLineString mls) {
            for (int i = 0; i < mls.getNumGeometries(); i++) {
                list.add((LineString) mls.getGeometryN(i));
            }
        } else if (geom instanceof GeometryCollection gc) {
            for (int i = 0; i < gc.getNumGeometries(); i++) {
                list.addAll(extractLineStrings(gc.getGeometryN(i)));
            }
        }
        return list;
    }

    private String buildGeoJsonFeatureCollection(List<Polygon> tables, int modulesPerTable, double moduleWattage) {
        GeoJsonWriter writer = new GeoJsonWriter();
        StringBuilder sb = new StringBuilder();
        sb.append("{\"type\":\"FeatureCollection\",\"features\":[");

        double tableKw = (modulesPerTable * moduleWattage) / 1000.0;

        for (int i = 0; i < tables.size(); i++) {
            if (i > 0) sb.append(",");
            String tableGeoJson = writer.write(tables.get(i));
            sb.append("{\"type\":\"Feature\",\"properties\":{")
                    .append("\"tableIndex\":").append(i + 1).append(",")
                    .append("\"modules\":").append(modulesPerTable).append(",")
                    .append("\"capacityKw\":").append(tableKw)
                    .append("},\"geometry\":").append(tableGeoJson).append("}");
        }

        sb.append("]}");
        return sb.toString();
    }
}

