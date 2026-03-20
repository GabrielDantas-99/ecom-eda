package com.ecomeda.inventory.kafka;

import com.ecomeda.events.order.OrderPlacedEvent;
import com.ecomeda.events.payment.PaymentConfirmedEvent;
import com.ecomeda.events.payment.PaymentFailedEvent;
import com.ecomeda.inventory.service.InventoryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class InventoryEventConsumer {

    private final InventoryService inventoryService;

    @KafkaListener(
            topics = "${kafka.topics.order-placed}",
            groupId = "${spring.kafka.consumer.group-id}",
            containerFactory = "orderPlacedFactory"
    )
    public void onOrderPlaced(@Payload OrderPlacedEvent event) {
        log.info("Recebido OrderPlaced. orderId={}, itens={}",
                event.orderId(), event.items().size());
        try {
            inventoryService.processOrderPlaced(event);
        } catch (Exception e) {
            log.error("Erro ao processar OrderPlaced. orderId={}, error={}",
                    event.orderId(), e.getMessage(), e);
        }
    }

    @KafkaListener(
            topics = "${kafka.topics.payment-confirmed}",
            groupId = "${spring.kafka.consumer.group-id}",
            containerFactory = "paymentConfirmedFactory"
    )
    public void onPaymentConfirmed(@Payload PaymentConfirmedEvent event) {
        log.info("Recebido PaymentConfirmed. orderId={}", event.orderId());
        try {
            inventoryService.confirmReservations(event.orderId());
        } catch (Exception e) {
            log.error("Erro ao processar PaymentConfirmed. orderId={}, error={}",
                    event.orderId(), e.getMessage(), e);
        }
    }

    @KafkaListener(
            topics = "${kafka.topics.payment-failed}",
            groupId = "${spring.kafka.consumer.group-id}",
            containerFactory = "paymentFailedFactory"
    )
    public void onPaymentFailed(@Payload PaymentFailedEvent event) {
        log.info("Recebido PaymentFailed. orderId={}", event.orderId());
        try {
            inventoryService.releaseReservations(event.orderId());
        } catch (Exception e) {
            log.error("Erro ao processar PaymentFailed. orderId={}, error={}",
                    event.orderId(), e.getMessage(), e);
        }
    }
}