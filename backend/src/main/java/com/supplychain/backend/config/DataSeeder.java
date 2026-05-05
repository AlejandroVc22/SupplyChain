package com.supplychain.backend.config;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import com.supplychain.backend.domain.PortMetric;
import com.supplychain.backend.domain.Port;
import com.supplychain.backend.domain.Role;
import com.supplychain.backend.domain.Shipment;
import com.supplychain.backend.domain.ShipmentStatus;
import com.supplychain.backend.domain.UserEntity;
import com.supplychain.backend.repository.PortMetricRepository;
import com.supplychain.backend.repository.PortRepository;
import com.supplychain.backend.repository.ShipmentRepository;
import com.supplychain.backend.repository.UserRepository;
import com.supplychain.backend.service.PredictionService;

@Component
public class DataSeeder implements CommandLineRunner {
    private final UserRepository userRepository;
    private final PortMetricRepository metricRepository;
    private final PortRepository portRepository;
    private final ShipmentRepository shipmentRepository;
    private final PasswordEncoder passwordEncoder;
    private final PredictionService predictionService;

    public DataSeeder(
        UserRepository userRepository,
        PortMetricRepository metricRepository,
        PortRepository portRepository,
        ShipmentRepository shipmentRepository,
        PasswordEncoder passwordEncoder,
        PredictionService predictionService
    ) {
        this.userRepository = userRepository;
        this.metricRepository = metricRepository;
        this.portRepository = portRepository;
        this.shipmentRepository = shipmentRepository;
        this.passwordEncoder = passwordEncoder;
        this.predictionService = predictionService;
    }

    @Override
    public void run(String... args) {
        seedUsers();
        seedPorts();
        seedShipments();
        seedMetrics();
        predictionService.rebuildPredictions();
    }

    private void seedUsers() {
        if (userRepository.count() > 0) {
            return;
        }
        UserEntity analyst = new UserEntity();
        analyst.setFullName("Alejandro Analyst");
        analyst.setEmail("analyst@supplychain.local");
        analyst.setPasswordHash(passwordEncoder.encode("Analyst123!"));
        analyst.setRole(Role.ANALYST);

        UserEntity operator = new UserEntity();
        operator.setFullName("Alejandro Operator");
        operator.setEmail("operator@supplychain.local");
        operator.setPasswordHash(passwordEncoder.encode("Operator123!"));
        operator.setRole(Role.OPERATOR);

        userRepository.saveAll(List.of(analyst, operator));
    }

    private void seedMetrics() {
        LocalDate today = LocalDate.now();

        // Seed once, but also ensure key demo ports appear in the historical chart even if
        // the app has already been started before (H2 is in-memory, but Docker restarts may vary).
        if (metricRepository.count() == 0) {
            List<PortMetric> seedData = List.of(
                metric("Puerto de Cartagena", "LatAm", today, 43, 56.2, 88.5, 4.2, 68.0, 28.0),
                metric("Puerto de Buenaventura", "LatAm", today, 57, 72.8, 92.3, 5.8, 62.5, 32.2),
                metric("Puerto de Barranquilla", "LatAm", today, 22, 38.6, 61.4, 2.9, 83.0, 12.8),
                metric("Puerto de Balboa", "Canal", today, 18, 33.4, 66.0, 3.2, 88.7, 9.7),
                metric("Puerto de Callao", "Pacific", today, 51, 68.5, 90.1, 6.4, 60.4, 30.1),
                metric("Puerto de Manzanillo", "NA", today, 24, 37.9, 71.9, 2.8, 84.5, 11.4)
            );
            metricRepository.saveAll(seedData);
            return;
        }

        // Ensure Barranquilla exists in the chart if metrics were seeded earlier without it.
        boolean hasBarranquilla = metricRepository.findAll().stream()
            .anyMatch(m -> m.getPortName() != null && m.getPortName().trim().equalsIgnoreCase("Puerto de Barranquilla"));
        if (!hasBarranquilla) {
            metricRepository.save(metric("Puerto de Barranquilla", "LatAm", today, 22, 38.6, 61.4, 2.9, 83.0, 12.8));
        }
    }

    private void seedPorts() {
        if (portRepository.count() > 0) {
            return;
        }
        List<Port> ports = List.of(
            // Base occupancy tuned so dashboard starts with: 1 congestionado, 2 riesgo, 2 normal
            port("Puerto de Cartagena", 1000, 650, 18.5),      // ~65% + algo de carga => RISK
            port("Puerto de Buenaventura", 1200, 850, 26.0),   // ~71% + llegadas/activos => CONGESTIONED
            port("Puerto de Barranquilla", 900, 520, 14.0),    // ~58% => NORMAL
            port("Puerto de Callao", 1100, 770, 23.2),         // ~70% => RISK
            port("Puerto de Balboa", 950, 260, 15.8)           // ~27% => NORMAL (baja)
        );
        portRepository.saveAll(ports);
    }

    private void seedShipments() {
        if (shipmentRepository.count() > 0) {
            return;
        }
        var ports = portRepository.findAll();
        if (ports.isEmpty()) {
            return;
        }

        Port buenaventura = ports.stream().filter(p -> p.getName().toLowerCase().contains("buenaventura")).findFirst().orElse(ports.getFirst());
        Port cartagena = ports.stream().filter(p -> p.getName().toLowerCase().contains("cartagena")).findFirst().orElse(ports.getFirst());
        Port barranquilla = ports.stream().filter(p -> p.getName().toLowerCase().contains("barranquilla")).findFirst().orElse(ports.getFirst());

        LocalDateTime now = LocalDateTime.now();
        List<Shipment> shipments = List.of(
            shipment(buenaventura, now.plusHours(4), "Contenedores", ShipmentStatus.IN_TRANSIT),
            shipment(buenaventura, now.plusHours(10), "Granel", ShipmentStatus.IN_TRANSIT),
            shipment(buenaventura, now.plusHours(14), "Refrigerada", ShipmentStatus.IN_TRANSIT),
            shipment(cartagena, now.plusHours(6), "Contenedores", ShipmentStatus.AT_PORT),
            shipment(cartagena, now.plusHours(30), "Automotriz", ShipmentStatus.IN_TRANSIT),
            shipment(barranquilla, now.plusHours(12), "Granel", ShipmentStatus.IN_TRANSIT)
        );
        shipmentRepository.saveAll(shipments);
    }

    private Shipment shipment(Port port, LocalDateTime arrival, String cargoType, ShipmentStatus status) {
        Shipment s = new Shipment();
        s.setPort(port);
        s.setArrivalDateTime(arrival);
        s.setCargoType(cargoType);
        s.setStatus(status);
        return s;
    }

    private Port port(String name, int max, int current, double unloadHours) {
        Port p = new Port();
        p.setName(name);
        p.setMaxCapacity(max);
        p.setCurrentCapacity(current);
        p.setAvgUnloadHours(unloadHours);
        return p;
    }

    private PortMetric metric(
        String portName,
        String region,
        LocalDate date,
        int queue,
        double turnaround,
        double yard,
        double weather,
        double labor,
        double customsDelay
    ) {
        PortMetric metric = new PortMetric();
        metric.setPortName(portName);
        metric.setRegion(region);
        metric.setMetricDate(date);
        metric.setVesselQueue(queue);
        metric.setAvgTurnaroundHours(turnaround);
        metric.setYardOccupancyPct(yard);
        metric.setWeatherSeverity(weather);
        metric.setLaborAvailabilityPct(labor);
        metric.setCustomsDelayHours(customsDelay);
        return metric;
    }
}
