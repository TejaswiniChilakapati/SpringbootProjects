package com.ecommerce.order.service;

import com.ecommerce.order.event.OrderPlacedEvent;
import com.ecommerce.order.model.Order;
import com.ecommerce.order.repository.OrderRepository;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class OrderService {
    private final OrderRepository repository;
    private final KafkaTemplate<String, OrderPlacedEvent> kafkaTemplate;

    @CircuitBreaker(name = "orderService", fallbackMethod = "fallbackCreateOrder")
    @Retry(name = "orderService")
    public Order createOrder(Order order) {
        order.setStatus("PENDING");
        Order saved = repository.save(order);
        
        saved.getLineItems().forEach(item -> 
            kafkaTemplate.send("order-events", new OrderPlacedEvent(saved.getId(), item.getProductId(), item.getQuantity()))
        );
        
        return saved;
    }

    public Order fallbackCreateOrder(Order order, Exception e) {
        order.setStatus("FAILED");
        return order;
    }
}
