package com.solarsaas.dto;

import lombok.*;

import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExclusionResponse {
    private UUID id;
    private String name;
    private String type;
    private String geoJson;
    private Double setbackM;
}
