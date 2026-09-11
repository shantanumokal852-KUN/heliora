package com.solarsaas.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class YieldResponse {
    private Double specificYieldKwhPerKwp;
    private Double performanceRatioPercent;
    private Double annualGenerationGwh;
    private Map<String, Double> monthlyGenerationMwh;
    private Double totalLossesPercent;
}
