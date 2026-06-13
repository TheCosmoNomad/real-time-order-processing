package com.example.orderservice;

import com.example.common.OrderEvent;
import com.example.common.OrderItem;
import com.example.common.OrderStatus;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

@Service
public class OrderProducer {

    private static final String ORDERS_CREATED_TOPIC = "orders.created";

    private final KafkaTemplate<String, OrderEvent> kafkaTemplate;

    public OrderProducer(KafkaTemplate<String, OrderEvent> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public String createOrder(String customerId, List<OrderItem> items) {
        String orderId = UUID.randomUUID().toString();

        OrderEvent orderEvent = new OrderEvent(
                orderId,
                customerId,
                items,
                OrderStatus.CREATED,
                LocalDateTime.now()
        );

        CompletableFuture<SendResult<String, OrderEvent>> future =
                kafkaTemplate.send(ORDERS_CREATED_TOPIC, orderId, orderEvent);

        future.whenComplete((result, ex) -> {
            if (ex == null) {
                System.out.println("[OrderProducer] Published OrderEvent to " + ORDERS_CREATED_TOPIC +
                        " [orderId=" + orderId + ", partition=" + result.getRecordMetadata().partition() + "]");
            } else {
                System.err.println("[OrderProducer] Failed to publish OrderEvent [orderId=" + orderId + "]: " + ex.getMessage());
            }
        });

        return orderId;
    }
}
