package com.ecomeda.events;

import com.ecomeda.events.catalog.ProductUpdatedEvent;
import com.ecomeda.events.inventory.StockFailedEvent;
import com.ecomeda.events.inventory.StockReservedEvent;
import com.ecomeda.events.order.OrderPlacedEvent;
import com.ecomeda.events.payment.PaymentConfirmedEvent;
import com.ecomeda.events.payment.PaymentFailedEvent;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Testes de serialização/desserialização dos eventos Kafka.
 *
 * O que cada teste valida:
 * 1. O objeto Java serializa para JSON sem exceção
 * 2. O JSON desserializa de volta para o objeto correto (round-trip)
 * 3. Os campos têm os nomes esperados no JSON (snake_case)
 * 4. LocalDateTime é serializado como string ISO-8601
 */
class EventSerializationTest {

    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        // Registra suporte a tipos Java 8+ (LocalDateTime, etc.)
        objectMapper.registerModule(new JavaTimeModule());
        // Garante que LocalDateTime seja serializado como string, não array
        objectMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    }

    @Test
    @DisplayName("OrderPlacedEvent deve serializar e desserializar corretamente")
    void orderPlacedEvent_serializationRoundTrip() throws Exception {
        // Arrange
        var event = new OrderPlacedEvent(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "cliente@email.com",
                List.of(
                        new OrderPlacedEvent.OrderItemEvent(
                                UUID.randomUUID(),
                                "SKU-001",
                                "Notebook Dell",
                                2,
                                new BigDecimal("4999.99")
                        )
                ),
                new BigDecimal("9999.98"),
                LocalDateTime.now()
        );

        // Act: serializa para JSON
        String json = objectMapper.writeValueAsString(event);

        // Assert: JSON contém campos em snake_case
        assertThat(json).contains("order_id");
        assertThat(json).contains("customer_id");
        assertThat(json).contains("customer_email");
        assertThat(json).contains("total_amount");
        assertThat(json).contains("placed_at");
        assertThat(json).contains("product_id");
        assertThat(json).contains("unit_price");

        // Act: desserializa de volta
        OrderPlacedEvent deserialized = objectMapper.readValue(json, OrderPlacedEvent.class);

        // Assert: dados preservados no round-trip
        assertThat(deserialized.orderId()).isEqualTo(event.orderId());
        assertThat(deserialized.customerEmail()).isEqualTo("cliente@email.com");
        assertThat(deserialized.items()).hasSize(1);
        assertThat(deserialized.items().get(0).sku()).isEqualTo("SKU-001");
        assertThat(deserialized.totalAmount()).isEqualByComparingTo("9999.98");
    }

    @Test
    @DisplayName("StockReservedEvent deve serializar e desserializar corretamente")
    void stockReservedEvent_serializationRoundTrip() throws Exception {
        var event = new StockReservedEvent(
                UUID.randomUUID(),
                UUID.randomUUID(),
                new java.math.BigDecimal("199.99"),   // <- adicionar esta linha
                List.of(
                        new StockReservedEvent.ReservationEvent(
                                UUID.randomUUID(), "SKU-001", 2
                        )
                ),
                LocalDateTime.now()
        );

        String json = objectMapper.writeValueAsString(event);

        assertThat(json).contains("order_id");
        assertThat(json).contains("reserved_at");
        assertThat(json).contains("reservations");

        StockReservedEvent deserialized = objectMapper.readValue(json, StockReservedEvent.class);

        assertThat(deserialized.orderId()).isEqualTo(event.orderId());
        assertThat(deserialized.reservations()).hasSize(1);
        assertThat(deserialized.reservations().get(0).sku()).isEqualTo("SKU-001");
    }

    @Test
    @DisplayName("StockFailedEvent deve serializar e desserializar corretamente")
    void stockFailedEvent_serializationRoundTrip() throws Exception {
        var event = new StockFailedEvent(
                UUID.randomUUID(),
                "Insufficient stock for SKUs: [SKU-001]",
                List.of("SKU-001"),
                LocalDateTime.now()
        );

        String json = objectMapper.writeValueAsString(event);

        assertThat(json).contains("order_id");
        assertThat(json).contains("failed_skus");
        assertThat(json).contains("failed_at");

        StockFailedEvent deserialized = objectMapper.readValue(json, StockFailedEvent.class);

        assertThat(deserialized.orderId()).isEqualTo(event.orderId());
        assertThat(deserialized.failedSkus()).containsExactly("SKU-001");
        assertThat(deserialized.reason()).contains("Insufficient stock");
    }

    @Test
    @DisplayName("PaymentConfirmedEvent deve serializar e desserializar corretamente")
    void paymentConfirmedEvent_serializationRoundTrip() throws Exception {
        var event = new PaymentConfirmedEvent(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "pi_3PqX2KGswOYbn4i40p3sVEtO",
                new BigDecimal("9999.98"),
                "BRL",
                LocalDateTime.now()
        );

        String json = objectMapper.writeValueAsString(event);

        assertThat(json).contains("order_id");
        assertThat(json).contains("transaction_id");
        assertThat(json).contains("gateway_transaction_id");
        assertThat(json).contains("confirmed_at");

        PaymentConfirmedEvent deserialized = objectMapper.readValue(json, PaymentConfirmedEvent.class);

        assertThat(deserialized.orderId()).isEqualTo(event.orderId());
        assertThat(deserialized.gatewayTransactionId()).isEqualTo("pi_3PqX2KGswOYbn4i40p3sVEtO");
        assertThat(deserialized.amount()).isEqualByComparingTo("9999.98");
    }

    @Test
    @DisplayName("PaymentFailedEvent deve serializar e desserializar corretamente")
    void paymentFailedEvent_serializationRoundTrip() throws Exception {
        var event = new PaymentFailedEvent(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "Your card was declined.",
                "card_declined",
                LocalDateTime.now()
        );

        String json = objectMapper.writeValueAsString(event);

        assertThat(json).contains("order_id");
        assertThat(json).contains("gateway_error_code");
        assertThat(json).contains("failed_at");

        PaymentFailedEvent deserialized = objectMapper.readValue(json, PaymentFailedEvent.class);

        assertThat(deserialized.orderId()).isEqualTo(event.orderId());
        assertThat(deserialized.gatewayErrorCode()).isEqualTo("card_declined");
    }

    @Test
    @DisplayName("ProductUpdatedEvent deve serializar e desserializar corretamente")
    void productUpdatedEvent_serializationRoundTrip() throws Exception {
        var event = new ProductUpdatedEvent(
                UUID.randomUUID(),
                "SKU-001",
                "Notebook Dell XPS",
                new BigDecimal("4999.99"),
                new BigDecimal("4499.99"),
                ProductUpdatedEvent.UpdateType.PRICE,
                LocalDateTime.now()
        );

        String json = objectMapper.writeValueAsString(event);

        assertThat(json).contains("product_id");
        assertThat(json).contains("old_price");
        assertThat(json).contains("new_price");
        assertThat(json).contains("update_type");
        assertThat(json).contains("PRICE");

        ProductUpdatedEvent deserialized = objectMapper.readValue(json, ProductUpdatedEvent.class);

        assertThat(deserialized.productId()).isEqualTo(event.productId());
        assertThat(deserialized.oldPrice()).isEqualByComparingTo("4999.99");
        assertThat(deserialized.newPrice()).isEqualByComparingTo("4499.99");
        assertThat(deserialized.updateType()).isEqualTo(ProductUpdatedEvent.UpdateType.PRICE);
    }

    @Test
    @DisplayName("LocalDateTime deve ser serializado como string ISO-8601, nao como array")
    void localDateTime_serializedAsIsoString() throws Exception {
        var event = new StockFailedEvent(
                UUID.randomUUID(),
                "test",
                List.of(),
                LocalDateTime.of(2026, 1, 15, 10, 30, 0)
        );

        String json = objectMapper.writeValueAsString(event);

        // Garante que a data é string, não array [2026, 1, 15, 10, 30, 0]
        assertThat(json).contains("2026-01-15T10:30:00");
        assertThat(json).doesNotContain("[2026,1,15");
    }
}