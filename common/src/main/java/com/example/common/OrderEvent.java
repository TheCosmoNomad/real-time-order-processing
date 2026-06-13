package com.example.common;

import java.time.LocalDateTime;
import java.util.List;

public record OrderEvent(
    String orderId,
    String customerId,
    List<OrderItem> items,
    OrderStatus status,
    LocalDateTime createdAt
) {}
