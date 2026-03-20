package com.ecomeda.order.kafka;

import com.ecomeda.events.inventory.StockFailedEvent;
import com.ecomeda.events.inventory.StockReservedEvent;
import com.ecomeda.events.payment.PaymentConfirmedEvent;
import com.ecomeda.events.payment.PaymentFailedEvent;
import com.ecomeda.order.service.OrderService;
import com.ecomeda.order.statemachine.OrderStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderEventConsumerTest {

    @Mock
    private OrderService orderService;

    @InjectMocks
    private OrderEventConsumer consumer;

    private final UUID orderId = UUID.randomUUID();

    @Test
    @DisplayName("StockReserved deve transicionar pedido para STOCK_RESERVED")
    void onStockReserved_shouldTransitionToStockReserved() {
        StockReservedEvent event = new StockReservedEvent(
                orderId, UUID.randomUUID(),
                new java.math.BigDecimal("99.99"),
                List.of(new StockReservedEvent.ReservationEvent(
                        UUID.randomUUID(), "SKU-001", 1)),
                LocalDateTime.now()
        );

        consumer.onStockReserved(event);

        verify(orderService).updateStatus(
                eq(orderId),
                eq(OrderStatus.STOCK_RESERVED),
                any(String.class)
        );
    }

    @Test
    @DisplayName("StockFailed deve transicionar pedido para CANCELED com motivo")
    void onStockFailed_shouldTransitionToCanceled() {
        StockFailedEvent event = new StockFailedEvent(
                orderId, "Insufficient stock for SKUs: [SKU-001]",
                List.of("SKU-001"), LocalDateTime.now()
        );

        consumer.onStockFailed(event);

        ArgumentCaptor<String> reasonCaptor = ArgumentCaptor.forClass(String.class);
        verify(orderService).updateStatus(
                eq(orderId),
                eq(OrderStatus.CANCELED),
                reasonCaptor.capture()
        );

        assertThat(reasonCaptor.getValue()).contains("SKU-001");
    }

    @Test
    @DisplayName("PaymentConfirmed deve transicionar pedido para PAID")
    void onPaymentConfirmed_shouldTransitionToPaid() {
        PaymentConfirmedEvent event = new PaymentConfirmedEvent(
                orderId, UUID.randomUUID(),
                "pi_test_abc123",
                new BigDecimal("199.99"), "BRL",
                LocalDateTime.now()
        );

        consumer.onPaymentConfirmed(event);

        ArgumentCaptor<String> reasonCaptor = ArgumentCaptor.forClass(String.class);
        verify(orderService).updateStatus(
                eq(orderId),
                eq(OrderStatus.PAID),
                reasonCaptor.capture()
        );

        assertThat(reasonCaptor.getValue()).contains("pi_test_abc123");
    }

    @Test
    @DisplayName("PaymentFailed deve transicionar pedido para CANCELED")
    void onPaymentFailed_shouldTransitionToCanceled() {
        PaymentFailedEvent event = new PaymentFailedEvent(
                orderId, UUID.randomUUID(),
                "Your card was declined.",
                "card_declined", LocalDateTime.now()
        );

        consumer.onPaymentFailed(event);

        ArgumentCaptor<String> reasonCaptor = ArgumentCaptor.forClass(String.class);
        verify(orderService).updateStatus(
                eq(orderId),
                eq(OrderStatus.CANCELED),
                reasonCaptor.capture()
        );

        assertThat(reasonCaptor.getValue()).contains("card_declined");
    }

    @Test
    @DisplayName("consumer nao deve propagar excecao quando orderService falhar")
    void consumer_shouldNotPropagateException_whenServiceFails() {
        StockReservedEvent event = new StockReservedEvent(
                orderId, UUID.randomUUID(),
                new java.math.BigDecimal("99.99"),
                List.of(), LocalDateTime.now()
        );

        doThrow(new RuntimeException("DB error"))
                .when(orderService).updateStatus(any(), any(), any());

        assertThatNoException().isThrownBy(() -> consumer.onStockReserved(event));
    }
}