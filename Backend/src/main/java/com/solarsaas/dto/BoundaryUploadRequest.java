package com.solarsaas.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BoundaryUploadRequest {
    @NotBlank(message = "GeoJSON content is required")
    private String geoJson;
}
