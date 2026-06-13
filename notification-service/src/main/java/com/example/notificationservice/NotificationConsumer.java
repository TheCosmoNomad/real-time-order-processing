package com.example.notificationservice;

import com.example.common.OrderEvent;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class NotificationConsumer {

    @KafkaListener(topics = "orders.created", groupId = "notification-group")
    public void consume(OrderEvent event) {
        System.out.println("Notification: Order " + event.orderId() + " received for customer " +
                event.customerId() + " with " + event.items().size() + " items");
    }
}
