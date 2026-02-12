package com.ecommerce.notification.consumer;

import com.ecommerce.notification.event.OrderPlacedEvent;
import com.ecommerce.notification.event.OrderStatusEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class NotificationConsumer {
    @KafkaListener(topics = "order-events", groupId = "notification-group")
    public void consumeOrderPlaced(OrderPlacedEvent event) {
        log.info("📦 ORDER PLACED - Order ID: {}, Product: {}, Quantity: {}", 
            event.getOrderId(), event.getProductId(), event.getQuantity());
    }
    
    @KafkaListener(topics = "order-status-events", groupId = "notification-status-group")
    public void consumeStatusChange(OrderStatusEvent event) {
        log.info("🔔 STATUS UPDATE - Order #{}: {} → {} | {}", 
            event.getOrderId(), event.getOldStatus(), event.getNewStatus(), event.getMessage());
    }
}
