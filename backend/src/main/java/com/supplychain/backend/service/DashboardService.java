package com.supplychain.backend.service;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Service;

import com.supplychain.backend.repository.PortRepository;
import com.supplychain.backend.repository.ShipmentRepository;
import com.supplychain.backend.domain.ShipmentStatus;
import com.supplychain.backend.web.dto.DashboardOverviewResponse;
import com.supplychain.backend.web.dto.OverviewKpisDto;
import com.supplychain.backend.web.dto.PortStatusDto;
import com.supplychain.backend.web.dto.PredictionDto;

@Service
public class DashboardService {
    private final PredictionService predictionService;
    private final PortRepository portRepository;
    private final ShipmentRepository shipmentRepository;
    private final OperationalPressureCalculator operationalPressureCalculator;

    public DashboardService(
        PredictionService predictionService,
        PortRepository portRepository,
        ShipmentRepository shipmentRepository,
        OperationalPressureCalculator operationalPressureCalculator
    ) {
        this.predictionService = predictionService;
        this.portRepository = portRepository;
        this.shipmentRepository = shipmentRepository;
        this.operationalPressureCalculator = operationalPressureCalculator;
    }

    public DashboardOverviewResponse getOverview() {
        List<PredictionDto> predictions = predictionService.getLatestPredictions();
        List<PortStatusDto> ports = portRepository.findAll().stream()
            .map(p -> {
                LocalDateTime now = LocalDateTime.now();
                long arrivalsNext24h = shipmentRepository.countArrivalsBetween(p.getId(), now, now.plusHours(24));
                long activeShipments = shipmentRepository.countByPortIdAndStatusIn(
                    p.getId(),
                    List.of(ShipmentStatus.IN_TRANSIT, ShipmentStatus.AT_PORT)
                );

                int maxCapacity = p.getMaxCapacity();
                long occupyingShipments = shipmentRepository.countByPortIdAndStatusIn(
                    p.getId(),
                    List.of(ShipmentStatus.AT_PORT, ShipmentStatus.HELD)
                );

                // Physical occupancy: base yard usage (CRUD) + cargo currently at port (AT_PORT/HELD).
                int baseUsedCapacity = Math.max(0, p.getCurrentCapacity());
                int shipmentUsedCapacity = Math.max(0, (int) (occupyingShipments * capacityUnitsPerShipment()));
                int usedCapacity = Math.min(maxCapacity, baseUsedCapacity + shipmentUsedCapacity);
                int remainingCapacity = Math.max(0, maxCapacity - usedCapacity);

                double occupancy = operationalPressureCalculator.physicalOccupancyPct(usedCapacity, maxCapacity);
                double pressure = operationalPressureCalculator.pressurePct(occupancy, arrivalsNext24h, activeShipments, 0);

                double estimatedWaitHours = operationalPressureCalculator.estimateWaitHours(p.getAvgUnloadHours(), pressure);

                String status = operationalPressureCalculator.resolveTrafficStatus(pressure, arrivalsNext24h);

                String alert = operationalPressureCalculator.alertFor(pressure, arrivalsNext24h);
                if (remainingCapacity <= 0) {
                    // Physical capacity exhausted: always surface the strongest operational warning.
                    status = "CONGESTIONED";
                    alert = "PUERTO LLENO: capacidad agotada. Reasignar envios o habilitar capacidad extraordinaria.";
                }

                return new PortStatusDto(
                    p.getId(),
                    p.getName(),
                    maxCapacity,
                    usedCapacity,
                    remainingCapacity,
                    occupancy,
                    pressure,
                    round2(estimatedWaitHours),
                    activeShipments,
                    status,
                    alert
                );
            })
            .sorted(Comparator.comparingDouble(PortStatusDto::occupancyPct).reversed())
            .toList();

        int monitoredPorts = ports.size();
        int criticalPorts = (int) predictions.stream().filter(p -> "CRITICAL".equals(p.riskLevel())).count();
        double avgRisk = predictions.stream().mapToDouble(PredictionDto::riskScore).average().orElse(0.0);
        String topRiskPort = predictions.stream().findFirst().map(PredictionDto::portName).orElse("N/A");

        OverviewKpisDto kpis = new OverviewKpisDto(
            monitoredPorts,
            criticalPorts,
            round2(avgRisk),
            topRiskPort
        );

        return new DashboardOverviewResponse(kpis, predictions, ports);
    }

    private double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    private int capacityUnitsPerShipment() {
        return 40;
    }
}
