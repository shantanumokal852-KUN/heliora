package com.solarsaas.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LayoutResponse {
    private UUID id;
    private UUID projectId;
    private String name;
    private Double moduleWattage;
    private Double moduleWidthM;
    private Double moduleLengthM;
    private Integer modulesPerRow;
    private Integer stringsOrRowsHigh;
    private Double tiltAngleDeg;
    private Double azimuthDeg;
    private Double pitchM;
    private Double tableGapM;
    private Double setbackM;
    private Integer totalTables;
    private Integer totalModules;
    private Double totalCapacityMwp;
    private Double groundCoverageRatio;
    private String layoutGeoJson;
    private Instant createdAt;
}
