package com.example.analyticsservice;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/analytics")
public class AnalyticsController {

    private final AnalyticsConsumer analyticsConsumer;

    public AnalyticsController(AnalyticsConsumer analyticsConsumer) {
        this.analyticsConsumer = analyticsConsumer;
    }

    @GetMapping
    public Map<String, Integer> getAnalytics() {
        return Map.of(
                "totalOrders", analyticsConsumer.getTotalOrders(),
                "confirmedOrders", analyticsConsumer.getConfirmedOrders(),
                "failedOrders", analyticsConsumer.getFailedOrders()
        );
    }
}
