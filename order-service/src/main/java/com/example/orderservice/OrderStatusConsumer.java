package com.example.orderservice;

import com.example.common.OrderStatus;
import com.example.common.OrderStatusEvent;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class OrderStatusConsumer {

    private final Map<String, OrderStatus> statusStore = new ConcurrentHashMap<>();

    public OrderStatus getStatus(String orderId) {
        return statusStore.get(orderId);
    }

    @KafkaListener(topics = "orders.status", groupId = "order-status-group")
    public void consume(OrderStatusEvent event) {
        System.out.println("[OrderStatusConsumer] Received status update [orderId=" + event.orderId() +
                ", status=" + event.status() + "]");
        statusStore.put(event.orderId(), event.status());
    }

    public Map<String, OrderStatus> getAllStatuses() {
        return Map.copyOf(statusStore);
    }
}
