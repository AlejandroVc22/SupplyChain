package com.supplychain.backend.web;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.supplychain.backend.service.ShipmentService;
import com.supplychain.backend.web.dto.ShipmentDto;
import com.supplychain.backend.web.dto.ShipmentUpsertRequest;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/shipments")
public class ShipmentController {
    private final ShipmentService shipmentService;

    public ShipmentController(ShipmentService shipmentService) {
        this.shipmentService = shipmentService;
    }

    @GetMapping
    public List<ShipmentDto> list() {
        return shipmentService.list();
    }

    @GetMapping("/{id}")
    public ShipmentDto get(@PathVariable long id) {
        return shipmentService.get(id);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('OPERATOR','ANALYST','ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public ShipmentDto create(@Valid @RequestBody ShipmentUpsertRequest request) {
        return shipmentService.create(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('OPERATOR','ANALYST','ADMIN')")
    public ShipmentDto update(@PathVariable long id, @Valid @RequestBody ShipmentUpsertRequest request) {
        return shipmentService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ANALYST','ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long id) {
        shipmentService.delete(id);
    }
}

