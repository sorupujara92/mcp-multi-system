package com.orders.service;

import com.orders.model.Order;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.util.Map;

@Component
public class OrderTools {

    private final Map<String, Order> orders = Map.of(
            "ORD-101", new Order("ORD-101", "Alice", "Mechanical Keyboard", new BigDecimal("149.99"), "SHIPPED"),
            "ORD-102", new Order("ORD-102", "Bob", "USB-C Dock", new BigDecimal("89.50"), "PROCESSING")
    );

    @Tool(
            name = "get_order_details",
            description = "Retrieve full order details including customer, item, total, and status by order ID."
    )
    public Mono<Order> getOrderDetails(
            @ToolParam(description = "The order ID, e.g., ORD-101", required = true) String orderId) {
        return Mono.justOrEmpty(orders.get(orderId))
                .switchIfEmpty(Mono.error(new IllegalArgumentException("Order not found: " + orderId)));
    }
}
