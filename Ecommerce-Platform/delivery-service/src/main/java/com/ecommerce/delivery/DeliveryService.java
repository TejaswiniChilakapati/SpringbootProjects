package com.ecommerce.delivery;

import com.ecommerce.delivery.event.OrderStatusEvent;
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
public class DeliveryService {
    private final KafkaTemplate<String, Map<String, Object>> kafkaTemplate;

    @KafkaListener(topics = "order-status-events", groupId = "delivery-group")
    public void handleShippingCompleted(OrderStatusEvent event) {
        try {
            if ("SHIPPED".equals(event.getNewStatus().toString())) {
                processDelivery(event.getOrderId());
            }
        } catch (Exception e) {
            log.error("❌ Failed to handle shipping event: {}", e.getMessage(), e);
            throw e;
        }
    }

    @Async
    public void processDelivery(Long orderId) {
        CompletableFuture.delayedExecutor(25, TimeUnit.SECONDS).execute(() -> {
            log.info("📍 Delivering order: {}", orderId);
            Map<String, Object> event = new HashMap<>();
            event.put("orderId", orderId);
            event.put("status", "DELIVERED");
            kafkaTemplate.send("delivery-events", event);
            log.info("✅ Delivered: {}", orderId);
        });
    }
}
