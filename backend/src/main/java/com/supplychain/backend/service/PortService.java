package com.supplychain.backend.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.supplychain.backend.domain.Port;
import com.supplychain.backend.repository.PortRepository;
import com.supplychain.backend.web.dto.PortDto;
import com.supplychain.backend.web.dto.PortUpsertRequest;

import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.NOT_FOUND;

@Service
public class PortService {
    private final PortRepository portRepository;

    public PortService(PortRepository portRepository) {
        this.portRepository = portRepository;
    }

    public List<PortDto> list() {
        return portRepository.findAll()
            .stream()
            .map(this::toDto)
            .toList();
    }

    public PortDto get(long id) {
        return toDto(portRepository.findById(id).orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Puerto no encontrado")));
    }

    @Transactional
    public PortDto create(PortUpsertRequest request) {
        validateCapacities(request.maxCapacity(), request.currentCapacity());
        if (portRepository.existsByNameIgnoreCase(request.name())) {
            throw new ResponseStatusException(BAD_REQUEST, "Ya existe un puerto con ese nombre");
        }
        Port port = new Port();
        port.setName(request.name().trim());
        port.setMaxCapacity(request.maxCapacity());
        port.setCurrentCapacity(request.currentCapacity());
        port.setAvgUnloadHours(request.avgUnloadHours());
        portRepository.save(port);
        return toDto(port);
    }

    @Transactional
    public PortDto update(long id, PortUpsertRequest request) {
        validateCapacities(request.maxCapacity(), request.currentCapacity());
        Port port = portRepository.findById(id).orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Puerto no encontrado"));
        portRepository.findByNameIgnoreCase(request.name())
            .filter(existing -> !existing.getId().equals(port.getId()))
            .ifPresent(existing -> {
                throw new ResponseStatusException(BAD_REQUEST, "Ya existe un puerto con ese nombre");
            });

        port.setName(request.name().trim());
        port.setMaxCapacity(request.maxCapacity());
        port.setCurrentCapacity(request.currentCapacity());
        port.setAvgUnloadHours(request.avgUnloadHours());
        return toDto(port);
    }

    @Transactional
    public void delete(long id) {
        if (!portRepository.existsById(id)) {
            throw new ResponseStatusException(NOT_FOUND, "Puerto no encontrado");
        }
        portRepository.deleteById(id);
    }

    private void validateCapacities(int max, int current) {
        if (current > max) {
            throw new ResponseStatusException(BAD_REQUEST, "La capacidad actual no puede ser mayor a la capacidad maxima");
        }
    }

    private PortDto toDto(Port port) {
        double occupancyPct = port.getMaxCapacity() == 0 ? 0 : (port.getCurrentCapacity() * 100.0 / port.getMaxCapacity());
        occupancyPct = Math.round(occupancyPct * 100.0) / 100.0;
        return new PortDto(
            port.getId(),
            port.getName(),
            port.getMaxCapacity(),
            port.getCurrentCapacity(),
            occupancyPct,
            port.getAvgUnloadHours()
        );
    }
}
