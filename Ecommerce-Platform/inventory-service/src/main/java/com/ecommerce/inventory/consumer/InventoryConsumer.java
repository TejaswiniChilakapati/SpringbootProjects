package com.ecommerce.inventory.consumer;

import com.ecommerce.inventory.event.OrderPlacedEvent;
import com.ecommerce.inventory.service.InventoryService;
import io.github.resilience4j.bulkhead.annotation.Bulkhead;
import io.github.resilience4j.ratelimiter.annotation.RateLimiter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class InventoryConsumer {
    private final InventoryService service;
    private final KafkaTemplate<String, OrderPlacedEvent> kafkaTemplate;

    @KafkaListener(topics = "order-events", groupId = "inventory-group")
    @Bulkhead(name = "inventoryService")
    @RateLimiter(name = "inventoryService")
    public void consume(OrderPlacedEvent event) {
        log.info("Received order event: {}", event);
        service.updateStock(event.getProductId(), event.getQuantity());
        kafkaTemplate.send("order-events", event);
    }
}
