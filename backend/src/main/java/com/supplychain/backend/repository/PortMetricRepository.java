package com.supplychain.backend.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.supplychain.backend.domain.PortMetric;

public interface PortMetricRepository extends JpaRepository<PortMetric, Long> {
    List<PortMetric> findTop20ByOrderByMetricDateDesc();
}
