package com.ecomeda.order.kafka;

import com.ecomeda.events.inventory.StockFailedEvent;
import com.ecomeda.events.inventory.StockReservedEvent;
import com.ecomeda.events.payment.PaymentConfirmedEvent;
import com.ecomeda.events.payment.PaymentFailedEvent;
import com.ecomeda.order.service.OrderService;
import com.ecomeda.order.statemachine.OrderStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class OrderEventConsumer {

    private final OrderService orderService;

    @KafkaListener(
            topics = "${kafka.topics.stock-reserved}",
            groupId = "${spring.kafka.consumer.group-id}",
            containerFactory = "stockReservedFactory"
    )
    public void onStockReserved(@Payload StockReservedEvent event) {
        log.info("Recebido StockReserved. orderId={}", event.orderId());

        try {
            orderService.updateStatus(
                    event.orderId(),
                    OrderStatus.STOCK_RESERVED,
                    "Estoque reservado pelo Inventory Service"
            );
        } catch (Exception e) {
            log.error("Erro ao processar StockReserved. orderId={}, error={}",
                    event.orderId(), e.getMessage(), e);
        }
    }

    @KafkaListener(
            topics = "${kafka.topics.stock-failed}",
            groupId = "${spring.kafka.consumer.group-id}",
            containerFactory = "stockFailedFactory"
    )
    public void onStockFailed(@Payload StockFailedEvent event) {
        log.info("Recebido StockFailed. orderId={}, reason={}",
                event.orderId(), event.reason());

        try {
            String reason = String.format("Estoque insuficiente: %s", event.reason());
            orderService.updateStatus(
                    event.orderId(),
                    OrderStatus.CANCELED,
                    reason
            );
        } catch (Exception e) {
            log.error("Erro ao processar StockFailed. orderId={}, error={}",
                    event.orderId(), e.getMessage(), e);
        }
    }

    @KafkaListener(
            topics = "${kafka.topics.payment-confirmed}",
            groupId = "${spring.kafka.consumer.group-id}",
            containerFactory = "paymentConfirmedFactory"
    )
    public void onPaymentConfirmed(@Payload PaymentConfirmedEvent event) {
        log.info("Recebido PaymentConfirmed. orderId={}, transactionId={}",
                event.orderId(), event.transactionId());

        try {
            String reason = String.format(
                    "Pagamento confirmado. Gateway transactionId: %s",
                    event.gatewayTransactionId()
            );
            orderService.updateStatus(
                    event.orderId(),
                    OrderStatus.PAID,
                    reason
            );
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
        log.info("Recebido PaymentFailed. orderId={}, reason={}",
                event.orderId(), event.reason());

        try {
            String reason = String.format(
                    "Pagamento recusado: %s (código: %s)",
                    event.reason(), event.gatewayErrorCode()
            );
            orderService.updateStatus(
                    event.orderId(),
                    OrderStatus.CANCELED,
                    reason
            );
        } catch (Exception e) {
            log.error("Erro ao processar PaymentFailed. orderId={}, error={}",
                    event.orderId(), e.getMessage(), e);
        }
    }
}