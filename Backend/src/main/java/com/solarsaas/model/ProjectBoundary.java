package com.solarsaas.model;

import jakarta.persistence.*;
import lombok.*;
import org.locationtech.jts.geom.Geometry;

import java.util.UUID;

@Entity
@Table(name = "project_boundaries")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProjectBoundary {
    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "project_id", nullable = false, unique = true)
    private Project project;

    @Column(name = "usable_area_sqm", nullable = false)
    private Double usableAreaSqm;

    @Column(name = "boundary_geom", columnDefinition = "geometry(Geometry,4326)", nullable = false)
    private Geometry boundaryGeom;
}
