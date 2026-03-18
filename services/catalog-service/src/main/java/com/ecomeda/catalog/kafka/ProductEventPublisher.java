package com.ecomeda.catalog.kafka;

import com.ecomeda.events.catalog.ProductUpdatedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;

import java.util.concurrent.CompletableFuture;

@Slf4j
@Component
@RequiredArgsConstructor
public class ProductEventPublisher {

    private final KafkaTemplate<String, ProductUpdatedEvent> kafkaTemplate;

    @Value("${kafka.topics.product-updated}")
    private String productUpdatedTopic;

    public void publishProductUpdated(ProductUpdatedEvent event) {
        String key = event.productId().toString();

        CompletableFuture<SendResult<String, ProductUpdatedEvent>> future =
                kafkaTemplate.send(productUpdatedTopic, key, event);

        future.whenComplete((result, exception) -> {
            if (exception != null) {
                log.error(
                        "Falha ao publicar ProductUpdated. productId={}, error={}",
                        event.productId(), exception.getMessage(), exception
                );
            } else {
                log.info(
                        "ProductUpdated publicado com sucesso. productId={}, " +
                                "topic={}, partition={}, offset={}",
                        event.productId(),
                        result.getRecordMetadata().topic(),
                        result.getRecordMetadata().partition(),
                        result.getRecordMetadata().offset()
                );
            }
        });
    }
}