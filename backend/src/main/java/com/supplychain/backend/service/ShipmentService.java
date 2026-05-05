package com.supplychain.backend.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.supplychain.backend.domain.Shipment;
import com.supplychain.backend.domain.ShipmentStatus;
import com.supplychain.backend.domain.Port;
import com.supplychain.backend.repository.PortRepository;
import com.supplychain.backend.repository.ShipmentRepository;
import com.supplychain.backend.web.dto.ShipmentDto;
import com.supplychain.backend.web.dto.ShipmentUpsertRequest;

import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.CONFLICT;
import static org.springframework.http.HttpStatus.NOT_FOUND;

@Service
public class ShipmentService {
    private final ShipmentRepository shipmentRepository;
    private final PortRepository portRepository;
    private final PredictionService predictionService;

    public ShipmentService(
        ShipmentRepository shipmentRepository,
        PortRepository portRepository,
        PredictionService predictionService
    ) {
        this.shipmentRepository = shipmentRepository;
        this.portRepository = portRepository;
        this.predictionService = predictionService;
    }

    public List<ShipmentDto> list() {
        return shipmentRepository.findAllWithPort().stream().map(this::toDto).toList();
    }

    public ShipmentDto get(long id) {
        Shipment shipment = shipmentRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Envio no encontrado"));
        shipment.getPort().getName();
        return toDto(shipment);
    }

    @Transactional
    public ShipmentDto create(ShipmentUpsertRequest request) {
        var port = portRepository.findById(request.portId())
            .orElseThrow(() -> new ResponseStatusException(BAD_REQUEST, "Puerto invalido"));
        ensurePortHasCapacity(port);

        Shipment shipment = new Shipment();
        shipment.setPort(port);
        shipment.setArrivalDateTime(request.arrivalDateTime());
        shipment.setCargoType(request.cargoType().trim());
        shipment.setStatus(parseStatus(request.status()));
        // Ensure the shipment is visible to prediction rebuild queries immediately.
        shipmentRepository.saveAndFlush(shipment);
        predictionService.rebuildPredictions();
        return toDto(shipment);
    }

    @Transactional
    public ShipmentDto update(long id, ShipmentUpsertRequest request) {
        Shipment shipment = shipmentRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Envio no encontrado"));

        var port = portRepository.findById(request.portId())
            .orElseThrow(() -> new ResponseStatusException(BAD_REQUEST, "Puerto invalido"));
        ensurePortHasCapacity(port);

        shipment.setPort(port);
        shipment.setArrivalDateTime(request.arrivalDateTime());
        shipment.setCargoType(request.cargoType().trim());
        shipment.setStatus(parseStatus(request.status()));
        // Force flush so rebuildPredictions() can read the updated row inside the same transaction.
        shipmentRepository.saveAndFlush(shipment);
        predictionService.rebuildPredictions();
        return toDto(shipment);
    }

    @Transactional
    public void delete(long id) {
        if (!shipmentRepository.existsById(id)) {
            throw new ResponseStatusException(NOT_FOUND, "Envio no encontrado");
        }
        shipmentRepository.deleteById(id);
        // Force flush so rebuildPredictions() can see the deletion before the transaction commits.
        shipmentRepository.flush();
        predictionService.rebuildPredictions();
    }

    private ShipmentStatus parseStatus(String status) {
        try {
            return ShipmentStatus.valueOf(status.trim().toUpperCase());
        } catch (Exception ex) {
            throw new ResponseStatusException(BAD_REQUEST, "Status invalido. Usa IN_TRANSIT, AT_PORT o HELD.");
        }
    }

    private void ensurePortHasCapacity(Port port) {
        int max = port.getMaxCapacity();
        int baseUsed = Math.max(0, port.getCurrentCapacity());
        long occupyingShipments = shipmentRepository.countByPortIdAndStatusIn(
            port.getId(),
            List.of(ShipmentStatus.AT_PORT, ShipmentStatus.HELD)
        );
        int used = Math.max(0, baseUsed + (int) (occupyingShipments * 40));
        if (max > 0 && used >= max) {
            throw new ResponseStatusException(CONFLICT, "Puerto lleno: no se pueden registrar mas envios para este puerto.");
        }
    }

    private ShipmentDto toDto(Shipment shipment) {
        return new ShipmentDto(
            shipment.getId(),
            shipment.getPort().getId(),
            shipment.getPort().getName(),
            shipment.getArrivalDateTime(),
            shipment.getCargoType(),
            shipment.getStatus().name()
        );
    }
}

