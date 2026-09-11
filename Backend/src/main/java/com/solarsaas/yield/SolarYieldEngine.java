package com.solarsaas.yield;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.Map;

@Component
public class SolarYieldEngine {

    private static final double[] GHI_BASELINE = {5.2, 5.8, 6.4, 6.8, 6.5, 5.2, 4.8, 4.9, 5.1, 5.5, 5.3, 5.0};
    private static final int[] DAYS_IN_MONTH = {31, 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31};
    private static final String[] MONTH_NAMES = {"Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"};
    private static final int[] MID_DAY_OF_YEAR = {17, 47, 75, 105, 135, 162, 198, 228, 258, 288, 318, 344};

    // Loss chain factors
    private static final double ETA_SOILING = 0.980;      // 2.0% loss
    private static final double ETA_MISMATCH = 0.970;     // 3.0% loss
    private static final double ETA_TEMPERATURE = 0.935;  // 6.5% loss
    private static final double ETA_INVERTER = 0.982;     // 1.8% loss
    private static final double ETA_AC_GRID = 0.985;      // 1.5% loss

    public YieldCalculationResult calculateYield(double capacityMwp, double tiltDeg, double latitude) {
        if (capacityMwp <= 0) {
            return YieldCalculationResult.builder()
                    .specificYieldKwhPerKwp(0.0)
                    .performanceRatioPercent(0.0)
                    .annualGenerationGwh(0.0)
                    .monthlyGenerationMwh(createEmptyMonthlyMap())
                    .totalLossesPercent(0.0)
                    .build();
        }

        double lat = Math.abs(latitude) > 0.001 ? latitude : 18.72;
        double tilt = tiltDeg > 0 ? tiltDeg : 15.0;

        // Overall Performance Ratio (PR) = product of efficiency factors
        double prFactor = ETA_SOILING * ETA_MISMATCH * ETA_TEMPERATURE * ETA_INVERTER * ETA_AC_GRID;
        double performanceRatioPercent = round(prFactor * 100.0, 2);
        double totalLossesPercent = round((1.0 - prFactor) * 100.0, 2);

        Map<String, Double> monthlyGenerationMwh = new LinkedHashMap<>();
        double totalAnnualMwh = 0.0;

        for (int m = 0; m < 12; m++) {
            int dayOfYear = MID_DAY_OF_YEAR[m];
            double declinationRad = Math.toRadians(23.45 * Math.sin(Math.toRadians((360.0 / 365.0) * (284 + dayOfYear))));
            double latRad = Math.toRadians(lat);
            double tiltRad = Math.toRadians(tilt);

            // Transposition factor Rb
            double cosZenith = Math.sin(latRad) * Math.sin(declinationRad) + Math.cos(latRad) * Math.cos(declinationRad);
            double cosTilted = Math.sin(latRad - tiltRad) * Math.sin(declinationRad) + Math.cos(latRad - tiltRad) * Math.cos(declinationRad);

            double rb = cosZenith > 0.001 ? Math.max(0.85, Math.min(1.35, cosTilted / cosZenith)) : 1.0;
            double poaIrradianceDaily = GHI_BASELINE[m] * rb;
            double monthlyPoaHours = poaIrradianceDaily * DAYS_IN_MONTH[m];

            double monthlyMwh = capacityMwp * monthlyPoaHours * prFactor;
            monthlyMwh = round(monthlyMwh, 2);
            monthlyGenerationMwh.put(MONTH_NAMES[m], monthlyMwh);

            totalAnnualMwh += monthlyMwh;
        }

        double annualGenerationGwh = round(totalAnnualMwh / 1000.0, 3);
        double specificYieldKwhPerKwp = round(totalAnnualMwh / capacityMwp, 1);

        return YieldCalculationResult.builder()
                .specificYieldKwhPerKwp(specificYieldKwhPerKwp)
                .performanceRatioPercent(performanceRatioPercent)
                .annualGenerationGwh(annualGenerationGwh)
                .monthlyGenerationMwh(monthlyGenerationMwh)
                .totalLossesPercent(totalLossesPercent)
                .build();
    }

    private Map<String, Double> createEmptyMonthlyMap() {
        Map<String, Double> map = new LinkedHashMap<>();
        for (String month : MONTH_NAMES) {
            map.put(month, 0.0);
        }
        return map;
    }

    private double round(double value, int places) {
        if (places < 0) throw new IllegalArgumentException();
        BigDecimal bd = BigDecimal.valueOf(value);
        bd = bd.setScale(places, RoundingMode.HALF_UP);
        return bd.doubleValue();
    }
}
