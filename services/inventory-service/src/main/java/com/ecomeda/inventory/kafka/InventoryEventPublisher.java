package com.ecomeda.inventory.kafka;

import com.ecomeda.events.inventory.StockFailedEvent;
import com.ecomeda.events.inventory.StockReservedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class InventoryEventPublisher {

    private final KafkaTemplate<String, StockReservedEvent> stockReservedTemplate;
    private final KafkaTemplate<String, StockFailedEvent> stockFailedTemplate;

    @Value("${kafka.topics.stock-reserved}")
    private String stockReservedTopic;

    @Value("${kafka.topics.stock-failed}")
    private String stockFailedTopic;

    public void publishStockReserved(StockReservedEvent event) {
        String key = event.orderId().toString();
        stockReservedTemplate.send(stockReservedTopic, key, event)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Falha ao publicar StockReserved. orderId={}, error={}",
                                event.orderId(), ex.getMessage(), ex);
                    } else {
                        log.info("StockReserved publicado. orderId={}, partition={}, offset={}",
                                event.orderId(),
                                result.getRecordMetadata().partition(),
                                result.getRecordMetadata().offset());
                    }
                });
    }

    public void publishStockFailed(StockFailedEvent event) {
        String key = event.orderId().toString();
        stockFailedTemplate.send(stockFailedTopic, key, event)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Falha ao publicar StockFailed. orderId={}, error={}",
                                event.orderId(), ex.getMessage(), ex);
                    } else {
                        log.info("StockFailed publicado. orderId={}, reason={}",
                                event.orderId(), event.reason());
                    }
                });
    }
}