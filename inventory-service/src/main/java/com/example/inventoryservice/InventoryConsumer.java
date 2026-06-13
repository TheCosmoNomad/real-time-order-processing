package com.example.inventoryservice;

import com.example.common.OrderEvent;
import com.example.common.OrderItem;
import com.example.common.OrderStatus;
import com.example.common.OrderStatusEvent;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class InventoryConsumer {

    private static final String ORDERS_STATUS_TOPIC = "orders.status";

    private final Map<String, Integer> stock = new ConcurrentHashMap<>();
    private final KafkaTemplate<String, OrderStatusEvent> kafkaTemplate;

    public InventoryConsumer(KafkaTemplate<String, OrderStatusEvent> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
        stock.put("p1", 10);
        stock.put("p2", 5);
        stock.put("p3", 20);
    }

    @KafkaListener(topics = "orders.created", groupId = "inventory-group")
    public void consume(OrderEvent event) {
        System.out.println("[InventoryConsumer] Processing order [orderId=" + event.orderId() +
                ", customerId=" + event.customerId() + ", items=" + event.items().size() + "]");

        boolean canReserve = tryReserveStock(event.items());

        OrderStatusEvent statusEvent;
        if (canReserve) {
            statusEvent = new OrderStatusEvent(event.orderId(), OrderStatus.CONFIRMED, Instant.now());
            System.out.println("[InventoryConsumer] Order " + event.orderId() + " CONFIRMED");
        } else {
            statusEvent = new OrderStatusEvent(event.orderId(), OrderStatus.FAILED, Instant.now());
            System.out.println("[InventoryConsumer] Order " + event.orderId() + " FAILED - insufficient stock");
        }

        kafkaTemplate.send(ORDERS_STATUS_TOPIC, event.orderId(), statusEvent);
        System.out.println("[InventoryConsumer] Published status event [orderId=" + event.orderId() +
                ", status=" + statusEvent.status() + "]");
    }

    private boolean tryReserveStock(List<OrderItem> items) {
        Map<String, Integer> tempStock = new ConcurrentHashMap<>(stock);

        for (OrderItem item : items) {
            int currentStock = tempStock.getOrDefault(item.productId(), 0);
            if (currentStock < item.quantity()) {
                return false;
            }
        }

        for (OrderItem item : items) {
            tempStock.merge(item.productId(), -item.quantity(), Integer::sum);
        }

        stock.clear();
        stock.putAll(tempStock);
        return true;
    }

    public Map<String, Integer> getStock() {
        return Map.copyOf(stock);
    }
}
