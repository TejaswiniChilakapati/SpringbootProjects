package com.ecommerce.inventory.consumer;

import com.ecommerce.inventory.event.InventoryReservationEvent;
import com.ecommerce.inventory.event.OrderPlacedEvent;
import com.ecommerce.inventory.service.InventoryService;
import io.github.resilience4j.bulkhead.annotation.Bulkhead;
import io.github.resilience4j.ratelimiter.annotation.RateLimiter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class InventoryConsumer {
    private final InventoryService service;
    private final KafkaTemplate<String, InventoryReservationEvent> kafkaTemplate;

    @KafkaListener(topics = "order-events", groupId = "inventory-group")
    @Bulkhead(name = "inventoryService")
    @RateLimiter(name = "inventoryService")
    public void handleOrderPlaced(OrderPlacedEvent event) {
        log.info("📦 Received order event: {}", event);
        boolean reserved = service.reserveStock(event.getProductId(), event.getQuantity());
        
        if (!reserved) {
            log.error("❌ Failed to reserve stock for order {}", event.getOrderId());
        }
    }
    
    @KafkaListener(topics = "inventory-reservation-events", groupId = "inventory-reservation-group", 
        containerFactory = "kafkaListenerContainerFactory")
    public void handleInventoryReservation(String message) {
        try {
            log.info("🔄 Received inventory reservation event: {}", message);
        } catch (Exception e) {
            log.error("Error processing inventory reservation: {}", e.getMessage());
        }
    }
}
