package com.solarsaas.entity;

import com.solarsaas.model.Project;
import jakarta.persistence.*;
import lombok.*;
import org.locationtech.jts.geom.Geometry;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "exclusion_zones")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExclusionZone {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "project_id", nullable = false)
    private Project project;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String type;

    @Column(name = "geom", columnDefinition = "geometry(Geometry,4326)", nullable = false)
    private Geometry geom;

    @Column(name = "setback_m", nullable = false)
    @Builder.Default
    private Double setbackM = 2.0;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = Instant.now();
        }
        if (this.setbackM == null) {
            this.setbackM = 2.0;
        }
    }
}
