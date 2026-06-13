package com.example.analyticsservice;

import com.example.common.OrderEvent;
import com.example.common.OrderStatus;
import com.example.common.OrderStatusEvent;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicInteger;

@Component
public class AnalyticsConsumer {

    private final AtomicInteger totalOrders = new AtomicInteger(0);
    private final AtomicInteger confirmedOrders = new AtomicInteger(0);
    private final AtomicInteger failedOrders = new AtomicInteger(0);

    @KafkaListener(topics = "orders.created", groupId = "analytics-group")
    public void onOrderCreated(OrderEvent event) {
        totalOrders.incrementAndGet();
        System.out.println("[AnalyticsConsumer] Order created [orderId=" + event.orderId() +
                "] - totalOrders=" + totalOrders.get());
    }

    @KafkaListener(topics = "orders.status", groupId = "analytics-group")
    public void onOrderStatus(OrderStatusEvent event) {
        if (event.status() == OrderStatus.CONFIRMED) {
            confirmedOrders.incrementAndGet();
            System.out.println("[AnalyticsConsumer] Order confirmed [orderId=" + event.orderId() +
                    "] - confirmedOrders=" + confirmedOrders.get());
        } else if (event.status() == OrderStatus.FAILED) {
            failedOrders.incrementAndGet();
            System.out.println("[AnalyticsConsumer] Order failed [orderId=" + event.orderId() +
                    "] - failedOrders=" + failedOrders.get());
        }
    }

    public int getTotalOrders() {
        return totalOrders.get();
    }

    public int getConfirmedOrders() {
        return confirmedOrders.get();
    }

    public int getFailedOrders() {
        return failedOrders.get();
    }
}
