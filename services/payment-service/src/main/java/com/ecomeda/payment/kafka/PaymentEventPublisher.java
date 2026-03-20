package com.ecomeda.payment.kafka;

import com.ecomeda.events.payment.PaymentConfirmedEvent;
import com.ecomeda.events.payment.PaymentFailedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class PaymentEventPublisher {

    private final KafkaTemplate<String, PaymentConfirmedEvent> confirmedTemplate;
    private final KafkaTemplate<String, PaymentFailedEvent> failedTemplate;

    @Value("${kafka.topics.payment-confirmed}")
    private String paymentConfirmedTopic;

    @Value("${kafka.topics.payment-failed}")
    private String paymentFailedTopic;

    public void publishPaymentConfirmed(PaymentConfirmedEvent event) {
        confirmedTemplate.send(paymentConfirmedTopic, event.orderId().toString(), event)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Falha ao publicar PaymentConfirmed. orderId={}, error={}",
                                event.orderId(), ex.getMessage(), ex);
                    } else {
                        log.info("PaymentConfirmed publicado. orderId={}, partition={}, offset={}",
                                event.orderId(),
                                result.getRecordMetadata().partition(),
                                result.getRecordMetadata().offset());
                    }
                });
    }

    public void publishPaymentFailed(PaymentFailedEvent event) {
        failedTemplate.send(paymentFailedTopic, event.orderId().toString(), event)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Falha ao publicar PaymentFailed. orderId={}, error={}",
                                event.orderId(), ex.getMessage(), ex);
                    } else {
                        log.info("PaymentFailed publicado. orderId={}, reason={}",
                                event.orderId(), event.reason());
                    }
                });
    }
}