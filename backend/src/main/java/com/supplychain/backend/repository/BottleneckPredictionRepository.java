package com.supplychain.backend.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.supplychain.backend.domain.BottleneckPrediction;

public interface BottleneckPredictionRepository extends JpaRepository<BottleneckPrediction, Long> {
    List<BottleneckPrediction> findTop10ByOrderByRiskScoreDesc();
}
