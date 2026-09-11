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
public class ProjectResponse {
    private UUID id;
    private String name;
    private String description;
    private Double targetCapacityMw;
    private String location;
    private String status;
    private Double usableAreaSqm;
    private String boundaryGeoJson;
    private Instant createdAt;
}
