package com.ecommerce.warehouse;

import com.ecommerce.warehouse.event.OrderStatusEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
@Slf4j
public class WarehouseService {
    private final KafkaTemplate<String, Map<String, Object>> kafkaTemplate;

    @KafkaListener(topics = "order-status-events", groupId = "warehouse-group")
    public void handleOrderConfirmed(OrderStatusEvent event) {
        if ("CONFIRMED".equals(event.getNewStatus().toString())) {
            processWarehouse(event.getOrderId());
        }
    }

    @Async
    public void processWarehouse(Long orderId) {
        CompletableFuture.delayedExecutor(15, TimeUnit.SECONDS).execute(() -> {
            log.info("📦 Processing warehouse for order: {}", orderId);
            boolean success = Math.random() > 0.05;
            
            Map<String, Object> warehouseEvent = new HashMap<>();
            warehouseEvent.put("orderId", orderId);
            warehouseEvent.put("status", success ? "COMPLETED" : "FAILED");
            warehouseEvent.put("message", success ? "Items picked" : "Item unavailable");
            
            kafkaTemplate.send("warehouse-events", warehouseEvent);
            log.info(success ? "✅ Warehouse completed: {}" : "Warehouse failed: {}", orderId);
        });
    }
}
