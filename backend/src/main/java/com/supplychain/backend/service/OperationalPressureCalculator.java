package com.supplychain.backend.service;

import org.springframework.stereotype.Component;

@Component
public class OperationalPressureCalculator {

    public double physicalOccupancyPct(int usedCapacity, int maxCapacity) {
        double base = maxCapacity == 0 ? 0 : (usedCapacity * 100.0 / maxCapacity);
        return round2(Math.max(0.0, Math.min(100.0, base)));
    }

    public double pressurePct(
        double physicalOccupancyPct,
        long arrivalsNext24h,
        long activeShipments,
        int additionalArrivalsNext24h
    ) {
        long arrivals = arrivalsNext24h + Math.max(0, additionalArrivalsNext24h);
        // Tuned for demo realism: arrivals/active ships increase pressure, but shouldn't saturate everything.
        double arrivalLoad = arrivals * 3.5;
        double activeLoad = activeShipments * 2.0;
        double effective = physicalOccupancyPct + arrivalLoad + activeLoad;
        return round2(Math.max(0.0, Math.min(100.0, effective)));
    }

    /**
     * Combines physical yard/berth occupancy (from the Port entity) with near-term inbound demand
     * (arrivals in the next 24h) and vessels currently being handled / en route.
     *
     * This is intentionally heuristic (demo-friendly): it makes the dashboard react when operators
     * create/update shipments without requiring them to manually edit port capacities every time.
     */
    public double effectiveOccupancyPct(
        int currentCapacity,
        int maxCapacity,
        long arrivalsNext24h,
        long activeShipments,
        int additionalArrivalsNext24h
    ) {
        double physical = physicalOccupancyPct(currentCapacity, maxCapacity);
        return pressurePct(physical, arrivalsNext24h, activeShipments, additionalArrivalsNext24h);
    }

    public String resolveTrafficStatus(double effectiveOccupancyPct, long arrivalsNext24h) {
        // Status is primarily driven by pressure (%). Arrivals act as an amplifier only when
        // the port already has meaningful operational load.
        if (effectiveOccupancyPct >= 85 || (arrivalsNext24h >= 4 && effectiveOccupancyPct >= 60)) {
            return "CONGESTIONED";
        }
        if (effectiveOccupancyPct >= 70 || (arrivalsNext24h >= 2 && effectiveOccupancyPct >= 45)) {
            return "RISK";
        }
        return "NORMAL";
    }

    public String alertFor(double effectiveOccupancyPct, long arrivalsNext24h) {
        // Always show an alert message when the status is not NORMAL.
        // CONGESTIONED
        if (effectiveOccupancyPct >= 85 || (arrivalsNext24h >= 4 && effectiveOccupancyPct >= 60)) {
            return "ALERTA: cuello de botella probable. Activar plan de contingencia y reasignar ventanas operativas.";
        }
        // RISK
        if (effectiveOccupancyPct >= 70 || (arrivalsNext24h >= 2 && effectiveOccupancyPct >= 45)) {
            return "Riesgo: monitoreo reforzado, priorizar descargas y coordinar arribos para evitar saturacion.";
        }
        // NORMAL: no alert
        return null;
    }

    public double estimateWaitHours(double avgUnloadHours, double effectiveOccupancyPct) {
        double occupancyFactor = Math.min(2.8, 0.65 + (effectiveOccupancyPct / 100.0) * 2.2);
        return avgUnloadHours * occupancyFactor;
    }

    public double congestionProbabilityPct(double effectiveOccupancyPct, long arrivalsNext24h) {
        double score = effectiveOccupancyPct * 0.9 + Math.min(10, arrivalsNext24h) * 4.5;
        return Math.max(0, Math.min(100, score));
    }

    public double estimatedCongestionInHours(double effectiveOccupancyPct, long arrivalsNext24h, double avgUnloadHours) {
        if (effectiveOccupancyPct < 70 && arrivalsNext24h < 2) {
            return 0;
        }
        double pressure = (effectiveOccupancyPct - 65) / 35.0 + Math.min(10, arrivalsNext24h) / 10.0;
        pressure = Math.max(0.15, pressure);
        return avgUnloadHours * 12 * pressure;
    }

    public double pressureRiskScore(double effectiveOccupancyPct, long arrivalsNext24h, long activeShipments) {
        // Since effectiveOccupancyPct is already clamped to [0..100], we use it as the main driver.
        double occ = clamp01(effectiveOccupancyPct / 100.0);
        double arr = clamp01(arrivalsNext24h / 4.0);
        double act = clamp01(activeShipments / 6.0);

        // Weighted score in the same 0..100 band used by PredictionService outputs.
        // Occupation dominates so that "too high" occupancy escalates risk to CRITICAL as expected.
        double score = 100.0 * (occ * 0.90 + arr * 0.07 + act * 0.03);

        // Hard guarantee for very high occupancy to reach the CRITICAL band.
        if (effectiveOccupancyPct >= 90.0) {
            score = Math.max(score, 90.0);
        }

        return round2(Math.max(0, Math.min(100, score)));
    }

    public String pressurePrimaryDriver(double effectiveOccupancyPct, long arrivalsNext24h, long activeShipments) {
        double occ = (effectiveOccupancyPct - 35.0) / 65.0;
        double arr = arrivalsNext24h / 6.0;
        double act = activeShipments / 8.0;

        double max = occ;
        String driver = "Presion por ocupacion efectiva (base + demanda inminente)";
        if (arr > max) {
            max = arr;
            driver = "Concentracion de llegadas en las proximas 24 horas";
        }
        if (act > max) {
            driver = "Carga operativa por buques activos (transito / en muelle)";
        }
        return driver;
    }

    private double clamp01(double v) {
        if (v <= 0) {
            return 0;
        }
        if (v >= 1) {
            return 1;
        }
        return v;
    }

    private double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
