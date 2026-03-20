package com.ecomeda.payment.service;

import com.ecomeda.events.inventory.StockReservedEvent;
import com.ecomeda.events.payment.PaymentConfirmedEvent;
import com.ecomeda.events.payment.PaymentFailedEvent;
import com.ecomeda.payment.entity.PaymentTransaction;
import com.ecomeda.payment.gateway.PaymentGateway;
import com.ecomeda.payment.kafka.PaymentEventPublisher;
import com.ecomeda.payment.repository.PaymentTransactionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock private PaymentTransactionRepository transactionRepository;
    @Mock private PaymentGateway paymentGateway;
    @Mock private PaymentEventPublisher eventPublisher;

    @InjectMocks
    private PaymentService paymentService;

    private UUID orderId;
    private UUID customerId;
    private StockReservedEvent stockReservedEvent;

    @BeforeEach
    void setUp() {
        orderId = UUID.randomUUID();
        customerId = UUID.randomUUID();

        stockReservedEvent = new StockReservedEvent(
                orderId, customerId,
                new BigDecimal("199.99"),
                List.of(new StockReservedEvent.ReservationEvent(
                        UUID.randomUUID(), "SKU-001", 2)),
                LocalDateTime.now()
        );
    }

    @Nested
    @DisplayName("processPayment")
    class ProcessPayment {

        @Test
        @DisplayName("deve confirmar pagamento e publicar PaymentConfirmed")
        void shouldConfirmPayment_andPublishEvent() {
            when(transactionRepository.existsByOrderId(orderId)).thenReturn(false);
            when(transactionRepository.save(any())).thenAnswer(inv -> {
                PaymentTransaction t = inv.getArgument(0);
                t.setId(UUID.randomUUID());
                return t;
            });
            when(paymentGateway.charge(any(), any(), any(), any()))
                    .thenReturn(PaymentGateway.PaymentResult.success(
                            "pi_test_123", "{\"status\":\"succeeded\"}"));

            paymentService.processPayment(stockReservedEvent);

            ArgumentCaptor<PaymentConfirmedEvent> captor =
                    ArgumentCaptor.forClass(PaymentConfirmedEvent.class);
            verify(eventPublisher).publishPaymentConfirmed(captor.capture());

            PaymentConfirmedEvent published = captor.getValue();
            assertThat(published.orderId()).isEqualTo(orderId);
            assertThat(published.gatewayTransactionId()).isEqualTo("pi_test_123");
            assertThat(published.amount()).isEqualByComparingTo("199.99");

            verify(eventPublisher, never()).publishPaymentFailed(any());
        }

        @Test
        @DisplayName("deve publicar PaymentFailed quando gateway recusa")
        void shouldPublishPaymentFailed_whenGatewayDeclines() {
            when(transactionRepository.existsByOrderId(orderId)).thenReturn(false);
            when(transactionRepository.save(any())).thenAnswer(inv -> {
                PaymentTransaction t = inv.getArgument(0);
                t.setId(UUID.randomUUID());
                return t;
            });
            when(paymentGateway.charge(any(), any(), any(), any()))
                    .thenReturn(PaymentGateway.PaymentResult.failure(
                            "card_declined", "Your card was declined."));

            paymentService.processPayment(stockReservedEvent);

            ArgumentCaptor<PaymentFailedEvent> captor =
                    ArgumentCaptor.forClass(PaymentFailedEvent.class);
            verify(eventPublisher).publishPaymentFailed(captor.capture());

            PaymentFailedEvent published = captor.getValue();
            assertThat(published.orderId()).isEqualTo(orderId);
            assertThat(published.gatewayErrorCode()).isEqualTo("card_declined");

            verify(eventPublisher, never()).publishPaymentConfirmed(any());
        }

        @Test
        @DisplayName("deve ignorar StockReserved duplicado (idempotência)")
        void shouldIgnoreDuplicate_whenAlreadyProcessed() {
            when(transactionRepository.existsByOrderId(orderId)).thenReturn(true);

            paymentService.processPayment(stockReservedEvent);

            verify(paymentGateway, never()).charge(any(), any(), any(), any());
            verify(eventPublisher, never()).publishPaymentConfirmed(any());
            verify(eventPublisher, never()).publishPaymentFailed(any());
        }

        @Test
        @DisplayName("deve usar totalAmount do evento para cobrança")
        void shouldUseEventTotalAmount_forCharge() {
            when(transactionRepository.existsByOrderId(orderId)).thenReturn(false);
            when(transactionRepository.save(any())).thenAnswer(inv -> {
                PaymentTransaction t = inv.getArgument(0);
                t.setId(UUID.randomUUID());
                return t;
            });
            when(paymentGateway.charge(any(), any(), any(), any()))
                    .thenReturn(PaymentGateway.PaymentResult.success("pi_test", "{}"));

            paymentService.processPayment(stockReservedEvent);

            ArgumentCaptor<BigDecimal> amountCaptor = ArgumentCaptor.forClass(BigDecimal.class);
            verify(paymentGateway).charge(any(), any(), amountCaptor.capture(), any());
            assertThat(amountCaptor.getValue()).isEqualByComparingTo("199.99");
        }
    }
}