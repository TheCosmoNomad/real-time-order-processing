package com.example.common;

import java.math.BigDecimal;

public record OrderItem(
    String productId,
    int quantity,
    BigDecimal price
) {}
