package com.supplychain.backend.service;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.supplychain.backend.domain.BottleneckPrediction;
import com.supplychain.backend.domain.Port;
import com.supplychain.backend.domain.PortMetric;
import com.supplychain.backend.domain.RiskLevel;
import com.supplychain.backend.domain.ShipmentStatus;
import com.supplychain.backend.repository.BottleneckPredictionRepository;
import com.supplychain.backend.repository.PortMetricRepository;
import com.supplychain.backend.repository.PortRepository;
import com.supplychain.backend.repository.ShipmentRepository;
import com.supplychain.backend.web.dto.PredictionDto;

@Service
public class PredictionService {
    private final PortMetricRepository metricRepository;
    private final BottleneckPredictionRepository predictionRepository;
    private final PortRepository portRepository;
    private final ShipmentRepository shipmentRepository;
    private final OperationalPressureCalculator operationalPressureCalculator;

    public PredictionService(
        PortMetricRepository metricRepository,
        BottleneckPredictionRepository predictionRepository,
        PortRepository portRepository,
        ShipmentRepository shipmentRepository,
        OperationalPressureCalculator operationalPressureCalculator
    ) {
        this.metricRepository = metricRepository;
        this.predictionRepository = predictionRepository;
        this.portRepository = portRepository;
        this.shipmentRepository = shipmentRepository;
        this.operationalPressureCalculator = operationalPressureCalculator;
    }

    public List<PredictionDto> getLatestPredictions() {
        return predictionRepository.findTop10ByOrderByRiskScoreDesc()
            .stream()
            .map(this::toDto)
            .toList();
    }

    public void rebuildPredictions() {
        predictionRepository.deleteAllInBatch();

        Map<String, PortMetric> latestMetricByPortName = latestMetricByPortName(metricRepository.findAll());

        LocalDateTime now = LocalDateTime.now();
        List<BottleneckPrediction> predictions = portRepository.findAll().stream()
            .map(port -> predictForPort(port, latestMetricByPortName.get(normalizePortKey(port.getName())), now))
            .sorted(Comparator.comparing(BottleneckPrediction::getRiskScore).reversed())
            .toList();
        predictionRepository.saveAll(predictions);
    }

    private BottleneckPrediction predictForPort(Port port, PortMetric metricOrNull, LocalDateTime now) {
        long arrivalsNext24h = shipmentRepository.countArrivalsBetween(port.getId(), now, now.plusHours(24));
        long activeShipments = shipmentRepository.countByPortIdAndStatusIn(
            port.getId(),
            List.of(ShipmentStatus.IN_TRANSIT, ShipmentStatus.AT_PORT)
        );

        long occupyingShipments = shipmentRepository.countByPortIdAndStatusIn(
            port.getId(),
            List.of(ShipmentStatus.AT_PORT, ShipmentStatus.HELD)
        );

        int maxCapacity = port.getMaxCapacity();
        int baseUsedCapacity = Math.max(0, port.getCurrentCapacity());
        int shipmentUsedCapacity = Math.max(0, (int) (occupyingShipments * 40));
        int usedCapacity = Math.min(maxCapacity, baseUsedCapacity + shipmentUsedCapacity);
        int remainingCapacity = Math.max(0, maxCapacity - usedCapacity);

        double occupancy = operationalPressureCalculator.physicalOccupancyPct(usedCapacity, maxCapacity);
        double pressure = operationalPressureCalculator.pressurePct(occupancy, arrivalsNext24h, activeShipments, 0);

        String portStatus = operationalPressureCalculator.resolveTrafficStatus(pressure, arrivalsNext24h);
        if (remainingCapacity <= 0) {
            portStatus = "CONGESTIONED";
        }

        double pressureRisk = operationalPressureCalculator.pressureRiskScore(pressure, arrivalsNext24h, activeShipments);
        String pressureDriver = operationalPressureCalculator.pressurePrimaryDriver(pressure, arrivalsNext24h, activeShipments);
        RiskLevel pressureLevel = riskLevelFromPortStatus(portStatus, pressureRisk);
        double alignedPressureRisk = alignRiskScoreToPortStatus(portStatus, pressureRisk);

        if (metricOrNull == null) {
            BottleneckPrediction prediction = new BottleneckPrediction();
            prediction.setPortName(port.getName());
            prediction.setRegion("N/A");
            prediction.setPredictionDate(now.toLocalDate());
            prediction.setRiskScore(round(alignedPressureRisk));
            prediction.setRiskLevel(pressureLevel);
            prediction.setPrimaryDriver(pressureDriver);
            prediction.setRecommendation(recommendationFor(pressureLevel, pressureDriver));
            return prediction;
        }

        double queueFactor = normalize(metricOrNull.getVesselQueue(), 5, 60);
        double turnaroundFactor = normalize(metricOrNull.getAvgTurnaroundHours(), 10, 96);
        double yardFactor = normalize(metricOrNull.getYardOccupancyPct(), 40, 100);
        double weatherFactor = normalize(metricOrNull.getWeatherSeverity(), 0, 10);
        double laborFactor = 1 - normalize(metricOrNull.getLaborAvailabilityPct(), 30, 100);
        double customsFactor = normalize(metricOrNull.getCustomsDelayHours(), 0, 72);

        double baselineRisk = 100 * (
            queueFactor * 0.24 +
                turnaroundFactor * 0.22 +
                yardFactor * 0.2 +
                weatherFactor * 0.1 +
                laborFactor * 0.14 +
                customsFactor * 0.1
        );

        // Blend historical metric signal with live operational pressure.
        // Then align the result to the current port status so UI is consistent (NORMAL/RISK/CONGESTIONED).
        double blendedRisk = (baselineRisk * 0.30) + (alignedPressureRisk * 0.70);
        blendedRisk = alignRiskScoreToPortStatus(portStatus, blendedRisk);

        RiskLevel level = riskLevelFromPortStatus(portStatus, blendedRisk);
        String baselineDriver = resolvePrimaryDriver(queueFactor, turnaroundFactor, yardFactor, weatherFactor, laborFactor, customsFactor);
        String primaryDriver = pickPrimaryDriver(blendedRisk, baselineRisk, pressureRisk, baselineDriver, pressureDriver);

        BottleneckPrediction prediction = new BottleneckPrediction();
        prediction.setPortName(metricOrNull.getPortName());
        prediction.setRegion(metricOrNull.getRegion());
        prediction.setPredictionDate(metricOrNull.getMetricDate());
        prediction.setRiskScore(round(blendedRisk));
        prediction.setRiskLevel(level);
        prediction.setPrimaryDriver(primaryDriver);
        prediction.setRecommendation(recommendationFor(level, primaryDriver));
        return prediction;
    }

    private RiskLevel riskLevelFromPortStatus(String portStatus, double riskScore) {
        // Enforce consistency between dashboard port status and prediction level.
        if ("CONGESTIONED".equals(portStatus)) {
            return RiskLevel.CRITICAL;
        }
        if ("RISK".equals(portStatus)) {
            RiskLevel level = resolveRiskLevel(riskScore);
            return level == RiskLevel.LOW ? RiskLevel.MEDIUM : level;
        }
        // NORMAL
        RiskLevel level = resolveRiskLevel(riskScore);
        return level == RiskLevel.CRITICAL ? RiskLevel.HIGH : level;
    }

    private double alignRiskScoreToPortStatus(String portStatus, double riskScore) {
        if ("CONGESTIONED".equals(portStatus)) {
            return Math.max(riskScore, 80.0);
        }
        if ("RISK".equals(portStatus)) {
            return Math.max(riskScore, 35.0);
        }
        // NORMAL
        return Math.min(riskScore, 59.99);
    }

    private Map<String, PortMetric> latestMetricByPortName(List<PortMetric> metrics) {
        Map<String, PortMetric> best = new HashMap<>();
        for (PortMetric m : metrics) {
            String key = normalizePortKey(m.getPortName());
            PortMetric existing = best.get(key);
            if (existing == null || m.getMetricDate().isAfter(existing.getMetricDate())) {
                best.put(key, m);
            }
        }
        return best;
    }

    private String normalizePortKey(String portName) {
        return portName == null ? "" : portName.trim().toLowerCase();
    }

    private String pickPrimaryDriver(
        double blendedRisk,
        double baselineRisk,
        double pressureRisk,
        String baselineDriver,
        String pressureDriver
    ) {
        // If live pressure dominates the blended score, surface the shipment-driven explanation.
        if (pressureRisk >= baselineRisk && blendedRisk >= 35) {
            return pressureDriver;
        }
        return baselineDriver;
    }

    private String resolvePrimaryDriver(
        double queue,
        double turnaround,
        double yard,
        double weather,
        double labor,
        double customs
    ) {
        double max = queue;
        String driver = "Congestion de buques en cola";
        if (turnaround > max) {
            max = turnaround;
            driver = "Tiempo de giro por encima de lo normal";
        }
        if (yard > max) {
            max = yard;
            driver = "Saturacion de patio de contenedores";
        }
        if (weather > max) {
            max = weather;
            driver = "Condiciones climaticas adversas";
        }
        if (labor > max) {
            max = labor;
            driver = "Disponibilidad laboral insuficiente";
        }
        if (customs > max) {
            driver = "Demoras en procesos aduaneros";
        }
        return driver;
    }

    private String recommendationFor(RiskLevel level, String primaryDriver) {
        return switch (level) {
            case LOW -> "Mantener monitoreo diario y reportes semanales de capacidad operativa.";
            case MEDIUM -> "Activar turnos preventivos y coordinar ventanas logisticas con navieras para mitigar impacto por: " + primaryDriver + ".";
            case HIGH -> "Escalar a comite operativo, aplicar priorizacion de cargas criticas y reforzar recursos en terreno. Factor dominante: " + primaryDriver + ".";
            case CRITICAL -> "Ejecutar protocolo de crisis: redistribuir volumen a puertos alternos, habilitar capacidad extraordinaria y notificar SLA en riesgo por: " + primaryDriver + ".";
        };
    }

    private RiskLevel resolveRiskLevel(double score) {
        if (score >= 80) {
            return RiskLevel.CRITICAL;
        }
        if (score >= 60) {
            return RiskLevel.HIGH;
        }
        if (score >= 35) {
            return RiskLevel.MEDIUM;
        }
        return RiskLevel.LOW;
    }

    private double normalize(double value, double min, double max) {
        if (value <= min) {
            return 0;
        }
        if (value >= max) {
            return 1;
        }
        return (value - min) / (max - min);
    }

    private double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    private PredictionDto toDto(BottleneckPrediction prediction) {
        return new PredictionDto(
            prediction.getPortName(),
            prediction.getRegion(),
            prediction.getPredictionDate(),
            prediction.getRiskScore(),
            prediction.getRiskLevel().name(),
            prediction.getPrimaryDriver(),
            prediction.getRecommendation()
        );
    }
}
