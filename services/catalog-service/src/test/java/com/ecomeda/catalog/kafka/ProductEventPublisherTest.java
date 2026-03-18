package com.ecomeda.catalog.kafka;

import com.ecomeda.events.catalog.ProductUpdatedEvent;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.apache.kafka.common.TopicPartition;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Testes unitários do ProductEventPublisher.
 *
 * Valida que:
 * 1. O evento é enviado para o tópico correto
 * 2. A chave da mensagem é o productId (garante particionamento correto)
 * 3. O payload é o evento correto
 * 4. Falhas no Kafka são logadas sem propagar exceção para o caller
 */
@ExtendWith(MockitoExtension.class)
class ProductEventPublisherTest {

    @Mock
    private KafkaTemplate<String, ProductUpdatedEvent> kafkaTemplate;

    @InjectMocks
    private ProductEventPublisher publisher;

    private ProductUpdatedEvent event;
    private UUID productId;

    @BeforeEach
    void setUp() {
        // Injeta o valor da @Value via ReflectionTestUtils
        // (alternativa ao @SpringBootTest apenas para injetar um String)
        ReflectionTestUtils.setField(publisher, "productUpdatedTopic", "product-updated");

        productId = UUID.randomUUID();

        event = new ProductUpdatedEvent(
                productId,
                "NOTEBOOK-DELL-A1B2",
                "Notebook Dell XPS",
                new BigDecimal("4999.99"),
                new BigDecimal("3999.99"),
                ProductUpdatedEvent.UpdateType.PRICE,
                LocalDateTime.now()
        );
    }

    @Test
    @DisplayName("deve publicar evento no tópico correto com productId como chave")
    void shouldPublishEvent_withCorrectTopicAndKey() {
        // Arrange: mock do KafkaTemplate retornando future bem-sucedido
        RecordMetadata metadata = new RecordMetadata(
                new TopicPartition("product-updated", 0), 0, 0, 0, 0, 0
        );
        ProducerRecord<String, ProductUpdatedEvent> record =
                new ProducerRecord<>("product-updated", productId.toString(), event);
        SendResult<String, ProductUpdatedEvent> sendResult =
                new SendResult<>(record, metadata);

        CompletableFuture<SendResult<String, ProductUpdatedEvent>> future =
                CompletableFuture.completedFuture(sendResult);

        when(kafkaTemplate.send(anyString(), anyString(), any(ProductUpdatedEvent.class)))
                .thenReturn(future);

        // Act
        publisher.publishProductUpdated(event);

        // Assert: captura os argumentos passados ao KafkaTemplate
        ArgumentCaptor<String> topicCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> keyCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<ProductUpdatedEvent> eventCaptor =
                ArgumentCaptor.forClass(ProductUpdatedEvent.class);

        verify(kafkaTemplate).send(
                topicCaptor.capture(),
                keyCaptor.capture(),
                eventCaptor.capture()
        );

        assertThat(topicCaptor.getValue()).isEqualTo("product-updated");
        assertThat(keyCaptor.getValue()).isEqualTo(productId.toString());
        assertThat(eventCaptor.getValue().productId()).isEqualTo(productId);
        assertThat(eventCaptor.getValue().updateType())
                .isEqualTo(ProductUpdatedEvent.UpdateType.PRICE);
    }

    @Test
    @DisplayName("não deve propagar exceção quando Kafka falha")
    void shouldNotPropagateException_whenKafkaFails() {
        // Arrange: simula falha no Kafka
        CompletableFuture<SendResult<String, ProductUpdatedEvent>> failedFuture =
                CompletableFuture.failedFuture(
                        new RuntimeException("Kafka broker unavailable")
                );

        when(kafkaTemplate.send(anyString(), anyString(), any(ProductUpdatedEvent.class)))
                .thenReturn(failedFuture);

        // Act + Assert: não deve lançar exceção
        // A falha é logada assincronamente mas não propaga para o caller
        // O produto foi salvo no banco, o evento simplesmente não chegou ao Kafka
        org.junit.jupiter.api.Assertions.assertDoesNotThrow(
                () -> publisher.publishProductUpdated(event)
        );
    }
}