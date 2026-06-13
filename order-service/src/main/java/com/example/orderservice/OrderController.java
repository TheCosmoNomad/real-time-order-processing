package com.example.orderservice;

import com.example.common.OrderStatus;
import com.example.common.OrderStatusEvent;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderProducer orderProducer;
    private final OrderStatusConsumer orderStatusConsumer;
    private final Map<String, SseEmitter> emitters = new ConcurrentHashMap<>();

    public OrderController(OrderProducer orderProducer, OrderStatusConsumer orderStatusConsumer) {
        this.orderProducer = orderProducer;
        this.orderStatusConsumer = orderStatusConsumer;
    }

    @PostMapping
    public Map<String, String> createOrder(
            @RequestParam String customerId,
            @RequestBody OrderController.OrderRequest request) {
        String orderId = orderProducer.createOrder(customerId, request.items().stream()
                .map(i -> new com.example.common.OrderItem(i.productId(), i.quantity(), i.price()))
                .toList());
        return Map.of("orderId", orderId);
    }

    @GetMapping("/{orderId}/status")
    public SseEmitter getOrderStatus(@PathVariable String orderId, HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-cache");
        response.setHeader("Connection", "keep-alive");
        response.setHeader("Content-Type", "text/event-stream");

        SseEmitter emitter = new SseEmitter(0L);

        emitters.put(orderId, emitter);

        OrderStatus currentStatus = orderStatusConsumer.getStatus(orderId);
        if (currentStatus != null) {
            try {
                emitter.send(SseEmitter.event()
                        .name("status")
                        .data(new OrderStatusEvent(orderId, currentStatus, Instant.now())));
            } catch (IOException e) {
                emitters.remove(orderId);
            }
        }

        emitter.onCompletion(() -> emitters.remove(orderId));
        emitter.onTimeout(() -> emitters.remove(orderId));

        return emitter;
    }

    public record OrderRequest(
            java.util.List<OrderController.ItemRequest> items
    ) {}

    public record ItemRequest(String productId, int quantity, java.math.BigDecimal price) {}
}
