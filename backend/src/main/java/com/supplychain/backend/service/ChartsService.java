package com.supplychain.backend.service;

import java.util.Set;
import java.util.List;

import org.springframework.stereotype.Service;

import com.supplychain.backend.repository.PortRepository;
import com.supplychain.backend.repository.PortMetricRepository;
import com.supplychain.backend.repository.ShipmentRepository;
import com.supplychain.backend.web.dto.ChartPointDto;
import com.supplychain.backend.web.dto.OccupancyTrendPointDto;

@Service
public class ChartsService {
    private final ShipmentRepository shipmentRepository;
    private final PortMetricRepository portMetricRepository;
    private final PortRepository portRepository;

    public ChartsService(ShipmentRepository shipmentRepository, PortMetricRepository portMetricRepository, PortRepository portRepository) {
        this.shipmentRepository = shipmentRepository;
        this.portMetricRepository = portMetricRepository;
        this.portRepository = portRepository;
    }

    public List<ChartPointDto> shipmentsByPort() {
        return shipmentRepository.findAllWithPort().stream()
            .collect(java.util.stream.Collectors.groupingBy(s -> s.getPort().getName(), java.util.stream.Collectors.counting()))
            .entrySet()
            .stream()
            .map(e -> new ChartPointDto(e.getKey(), e.getValue()))
            .sorted((a, b) -> Double.compare(b.value(), a.value()))
            .toList();
    }

    public List<OccupancyTrendPointDto> occupancyTrend() {
        Set<String> existingPortNames = portRepository.findAll().stream()
            .map(p -> normalizeKey(p.getName()))
            .collect(java.util.stream.Collectors.toSet());

        return portMetricRepository.findTop20ByOrderByMetricDateDesc().stream()
            .filter(m -> existingPortNames.contains(normalizeKey(m.getPortName())))
            .map(m -> new OccupancyTrendPointDto(
                m.getMetricDate(),
                m.getPortName(),
                round2(m.getYardOccupancyPct())
            ))
            .toList();
    }

    private String normalizeKey(String name) {
        return name == null ? "" : name.trim().toLowerCase();
    }

    private double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}

