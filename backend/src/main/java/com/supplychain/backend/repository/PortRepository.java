package com.supplychain.backend.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.supplychain.backend.domain.Port;

public interface PortRepository extends JpaRepository<Port, Long> {
    Optional<Port> findByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCase(String name);
}
