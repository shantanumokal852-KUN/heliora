package com.solarsaas.yield;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class YieldCalculationResult {
    private Double specificYieldKwhPerKwp;
    private Double performanceRatioPercent;
    private Double annualGenerationGwh;
    private Map<String, Double> monthlyGenerationMwh;
    private Double totalLossesPercent;
}
