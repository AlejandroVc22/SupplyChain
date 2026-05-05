package com.supplychain.backend.web;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.supplychain.backend.service.ChartsService;
import com.supplychain.backend.web.dto.ChartPointDto;
import com.supplychain.backend.web.dto.OccupancyTrendPointDto;

@RestController
@RequestMapping("/api/charts")
public class ChartsController {
    private final ChartsService chartsService;

    public ChartsController(ChartsService chartsService) {
        this.chartsService = chartsService;
    }

    @GetMapping("/shipments-by-port")
    public List<ChartPointDto> shipmentsByPort() {
        return chartsService.shipmentsByPort();
    }

    @GetMapping("/occupancy-trend")
    public List<OccupancyTrendPointDto> occupancyTrend() {
        return chartsService.occupancyTrend();
    }
}

