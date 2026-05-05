package com.supplychain.backend.domain;

import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "port_metrics")
public class PortMetric {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String portName;

    @Column(nullable = false)
    private String region;

    @Column(nullable = false)
    private LocalDate metricDate;

    @Column(nullable = false)
    private Integer vesselQueue;

    @Column(nullable = false)
    private Double avgTurnaroundHours;

    @Column(nullable = false)
    private Double yardOccupancyPct;

    @Column(nullable = false)
    private Double weatherSeverity;

    @Column(nullable = false)
    private Double laborAvailabilityPct;

    @Column(nullable = false)
    private Double customsDelayHours;
}
