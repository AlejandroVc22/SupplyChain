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

import com.supplychain.backend.service.PortService;
import com.supplychain.backend.web.dto.PortDto;
import com.supplychain.backend.web.dto.PortUpsertRequest;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/ports")
public class PortController {
    private final PortService portService;

    public PortController(PortService portService) {
        this.portService = portService;
    }

    @GetMapping
    public List<PortDto> list() {
        return portService.list();
    }

    @GetMapping("/{id}")
    public PortDto get(@PathVariable long id) {
        return portService.get(id);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ANALYST','ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public PortDto create(@Valid @RequestBody PortUpsertRequest request) {
        return portService.create(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ANALYST','ADMIN')")
    public PortDto update(@PathVariable long id, @Valid @RequestBody PortUpsertRequest request) {
        return portService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ANALYST','ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long id) {
        portService.delete(id);
    }
}

