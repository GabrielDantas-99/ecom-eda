package com.ecomeda.events.payment;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Evento publicado pelo Payment Service no tópico "payment-confirmed".
 *
 * Indica que o pagamento foi processado com sucesso pelo gateway (Stripe).
 * É o evento que finaliza o Happy Path da Saga.
 *
 * Consumers: Order Service, Inventory Service
 *
 * Order Service: atualiza status STOCK_RESERVED -> PAID
 * Inventory Service: confirma reservas (RESERVED -> CONFIRMED),
 *                    deduzindo definitivamente do estoque total
 */
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public record PaymentConfirmedEvent(

        UUID orderId,

        /**
         * ID interno da transação no Payment Service.
         */
        UUID transactionId,

        /**
         * ID da transação no Stripe (ex: "pi_3PqX2KGswOYbn4i40p3sVEtO").
         * Prefixo "pi_" indica Payment Intent no Stripe.
         */
        String gatewayTransactionId,

        BigDecimal amount,

        String currency,

        @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
        LocalDateTime confirmedAt

) {}