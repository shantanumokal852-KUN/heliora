package com.solarsaas.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GenerateLayoutRequest {
    private String name;

    @Builder.Default
    private Double moduleWattage = 550.0;

    @Builder.Default
    private Double moduleWidthM = 1.134;

    @Builder.Default
    private Double moduleLengthM = 2.278;

    @Builder.Default
    private Integer modulesPerRow = 28;

    @Builder.Default
    private Integer stringsOrRowsHigh = 2;

    @Builder.Default
    private Double tiltAngleDeg = 15.0;

    @Builder.Default
    private Double azimuthDeg = 180.0;

    @Builder.Default
    private Double pitchM = 6.0;

    @Builder.Default
    private Double tableGapM = 0.5;

    @Builder.Default
    private Double setbackM = 5.0;
}
