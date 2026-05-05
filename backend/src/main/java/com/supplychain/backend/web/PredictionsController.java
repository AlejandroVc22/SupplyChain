package com.supplychain.backend.web;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.supplychain.backend.service.PortInsightService;
import com.supplychain.backend.web.dto.PortInsightDto;

@RestController
@RequestMapping("/api/predictions")
public class PredictionsController {
    private final PortInsightService portInsightService;

    public PredictionsController(PortInsightService portInsightService) {
        this.portInsightService = portInsightService;
    }

    @GetMapping("/port")
    public PortInsightDto port(@RequestParam long portId) {
        return portInsightService.insight(portId);
    }

    @GetMapping("/simulate")
    public PortInsightDto simulate(@RequestParam long portId, @RequestParam int additionalArrivalsNext24h) {
        return portInsightService.simulate(portId, additionalArrivalsNext24h);
    }
}

