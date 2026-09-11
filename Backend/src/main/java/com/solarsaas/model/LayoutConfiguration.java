package com.solarsaas.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "layout_configurations")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LayoutConfiguration {
    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "project_id", nullable = false)
    private Project project;

    @Column(nullable = false)
    private String name;

    @Builder.Default
    @Column(name = "module_wattage", nullable = false)
    private Double moduleWattage = 550.0;

    @Builder.Default
    @Column(name = "module_width_m", nullable = false)
    private Double moduleWidthM = 1.134;

    @Builder.Default
    @Column(name = "module_length_m", nullable = false)
    private Double moduleLengthM = 2.278;

    @Builder.Default
    @Column(name = "modules_per_row", nullable = false)
    private Integer modulesPerRow = 28;

    @Builder.Default
    @Column(name = "strings_or_rows_high", nullable = false)
    private Integer stringsOrRowsHigh = 2;

    @Builder.Default
    @Column(name = "tilt_angle_deg", nullable = false)
    private Double tiltAngleDeg = 15.0;

    @Builder.Default
    @Column(name = "azimuth_deg", nullable = false)
    private Double azimuthDeg = 180.0;

    @Builder.Default
    @Column(name = "pitch_m", nullable = false)
    private Double pitchM = 6.0;

    @Builder.Default
    @Column(name = "table_gap_m", nullable = false)
    private Double tableGapM = 0.5;

    @Builder.Default
    @Column(name = "setback_m", nullable = false)
    private Double setbackM = 5.0;

    @Column(name = "total_tables")
    private Integer totalTables;

    @Column(name = "total_modules")
    private Integer totalModules;

    @Column(name = "total_capacity_mwp")
    private Double totalCapacityMwp;

    @Column(name = "ground_coverage_ratio")
    private Double groundCoverageRatio;

    @Column(name = "layout_geojson", columnDefinition = "TEXT")
    private String layoutGeoJson;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = Instant.now();
        }
        if (this.name == null || this.name.isBlank()) {
            this.name = "Solar Layout Configuration";
        }
    }
}
