package com.ecomeda.payment.kafka;

import com.ecomeda.events.inventory.StockReservedEvent;
import com.ecomeda.payment.service.PaymentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

/**
 * Consumer Kafka do Payment Service.
 *
 * Consome StockReserved e dispara o processamento do pagamento.
 * É o único consumer deste serviço: o Payment Service não precisa
 * reagir a outros eventos pois não tem estado para compensar.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PaymentEventConsumer {

    private final PaymentService paymentService;

    @KafkaListener(
            topics = "${kafka.topics.stock-reserved}",
            groupId = "${spring.kafka.consumer.group-id}",
            containerFactory = "stockReservedFactory"
    )
    public void onStockReserved(@Payload StockReservedEvent event) {
        log.info("Recebido StockReserved. orderId={}, amount={}",
                event.orderId(), event.totalAmount());
        try {
            paymentService.processPayment(event);
        } catch (Exception e) {
            log.error("Erro ao processar StockReserved. orderId={}, error={}",
                    event.orderId(), e.getMessage(), e);
        }
    }
}