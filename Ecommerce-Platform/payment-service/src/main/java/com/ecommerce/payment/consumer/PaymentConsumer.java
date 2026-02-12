package com.ecommerce.payment.consumer;

import com.ecommerce.payment.event.OrderPlacedEvent;
import com.ecommerce.payment.service.PaymentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentConsumer {
    private final PaymentService paymentService;

    @KafkaListener(topics = "order-payment-events", groupId = "payment-group")
    public void handleOrderPlaced(OrderPlacedEvent event) {
        try {
            log.info("📥 Received order for payment: {}", event.getOrderId());
            paymentService.processPayment(event);
        } catch (Exception e) {
            log.error("❌ Failed to process payment event for order {}: {}", event.getOrderId(), e.getMessage(), e);
            throw e;
        }
    }
}
