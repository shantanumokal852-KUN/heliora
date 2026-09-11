package com.solarsaas.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateExclusionRequest {

    @NotBlank(message = "Exclusion zone name is required")
    private String name;

    @NotBlank(message = "Exclusion zone type is required")
    private String type;

    @NotBlank(message = "GeoJSON geometry is required")
    private String geoJson;

    private Double setbackM;
}
