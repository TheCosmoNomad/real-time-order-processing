package com.example.common;

import java.time.Instant;

public record OrderStatusEvent(
    String orderId,
    OrderStatus status,
    Instant updatedAt
) {}
