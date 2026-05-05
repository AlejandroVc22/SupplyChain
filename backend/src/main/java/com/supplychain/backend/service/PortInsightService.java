package com.supplychain.backend.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.supplychain.backend.domain.ShipmentStatus;
import com.supplychain.backend.repository.PortRepository;
import com.supplychain.backend.repository.ShipmentRepository;
import com.supplychain.backend.web.dto.PortInsightDto;

import static org.springframework.http.HttpStatus.NOT_FOUND;

@Service
public class PortInsightService {
    private final PortRepository portRepository;
    private final ShipmentRepository shipmentRepository;
    private final OperationalPressureCalculator operationalPressureCalculator;

    public PortInsightService(
        PortRepository portRepository,
        ShipmentRepository shipmentRepository,
        OperationalPressureCalculator operationalPressureCalculator
    ) {
        this.portRepository = portRepository;
        this.shipmentRepository = shipmentRepository;
        this.operationalPressureCalculator = operationalPressureCalculator;
    }

    public PortInsightDto insight(long portId) {
        var port = portRepository.findById(portId).orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Puerto no encontrado"));
        return compute(portId, port.getName(), port.getCurrentCapacity(), port.getMaxCapacity(), port.getAvgUnloadHours(), 0);
    }

    public PortInsightDto simulate(long portId, int additionalArrivalsNext24h) {
        var port = portRepository.findById(portId).orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Puerto no encontrado"));
        return compute(portId, port.getName(), port.getCurrentCapacity(), port.getMaxCapacity(), port.getAvgUnloadHours(), additionalArrivalsNext24h);
    }

    private PortInsightDto compute(
        long portId,
        String portName,
        int currentCapacity,
        int maxCapacity,
        double avgUnloadHours,
        int additionalArrivalsNext24h
    ) {
        LocalDateTime now = LocalDateTime.now();
        long arrivalsNext24hBase = shipmentRepository.countArrivalsBetween(portId, now, now.plusHours(24));
        long arrivalsNext24h = arrivalsNext24hBase + Math.max(0, additionalArrivalsNext24h);

        long activeShipments = shipmentRepository.countByPortIdAndStatusIn(
            portId,
            List.of(ShipmentStatus.IN_TRANSIT, ShipmentStatus.AT_PORT)
        );

        long occupyingShipments = shipmentRepository.countByPortIdAndStatusIn(
            portId,
            List.of(ShipmentStatus.AT_PORT, ShipmentStatus.HELD)
        );

        // Physical occupancy: base yard usage (CRUD) + cargo currently at port (AT_PORT/HELD).
        int baseUsedCapacity = Math.max(0, currentCapacity);
        int shipmentUsedCapacity = Math.max(0, (int) (occupyingShipments * 40));
        int usedCapacity = Math.min(maxCapacity, baseUsedCapacity + shipmentUsedCapacity);

        double occupancyPct = operationalPressureCalculator.physicalOccupancyPct(usedCapacity, maxCapacity);
        double pressurePct = operationalPressureCalculator.pressurePct(
            occupancyPct,
            arrivalsNext24hBase,
            activeShipments,
            additionalArrivalsNext24h
        );

        double estimatedWaitHours = operationalPressureCalculator.estimateWaitHours(avgUnloadHours, pressurePct);
        String status = operationalPressureCalculator.resolveTrafficStatus(pressurePct, arrivalsNext24h);

        double probability = operationalPressureCalculator.congestionProbabilityPct(pressurePct, arrivalsNext24h);
        double congestionInHours = operationalPressureCalculator.estimatedCongestionInHours(pressurePct, arrivalsNext24h, avgUnloadHours);

        String alert = operationalPressureCalculator.alertFor(pressurePct, arrivalsNext24h);
        if (alert == null) {
            if ("CONGESTIONED".equals(status)) {
                alert = "Alta probabilidad de cuello de botella";
            } else if ("RISK".equals(status)) {
                alert = "Riesgo moderado: monitoreo reforzado";
            }
        }

        return new PortInsightDto(
            portId,
            portName,
            occupancyPct,
            pressurePct,
            arrivalsNext24h,
            activeShipments,
            round2(estimatedWaitHours),
            round2(probability),
            round2(congestionInHours),
            status,
            alert
        );
    }

    private double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}

