package com.ecommerce.shipping;

import com.ecommerce.shipping.event.OrderStatusEvent;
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
public class ShippingService {
    private final KafkaTemplate<String, Map<String, Object>> kafkaTemplate;

    @KafkaListener(topics = "order-status-events", groupId = "shipping-group")
    public void handleWarehouseCompleted(OrderStatusEvent event) {
        if ("PROCESSING".equals(event.getNewStatus().toString())) {
            processShipping(event.getOrderId());
        }
    }

    @Async
    public void processShipping(Long orderId) {
        CompletableFuture.delayedExecutor(20, TimeUnit.SECONDS).execute(() -> {
            log.info("🚚 Shipping order: {}", orderId);
            Map<String, Object> event = new HashMap<>();
            event.put("orderId", orderId);
            event.put("status", "COMPLETED");
            kafkaTemplate.send("shipping-events", event);
            log.info("✅ Shipped: {}", orderId);
        });
    }
}
