package com.ecomeda.events.payment;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Evento publicado pelo Payment Service no tópico "payment-failed".
 *
 * Indica que o gateway de pagamento recusou ou falhou ao processar
 * a cobrança. Dispara as transações compensatórias da Saga.
 *
 * Consumers: Order Service, Inventory Service
 *
 * Order Service: atualiza status STOCK_RESERVED -> CANCELED
 * Inventory Service: libera as reservas do pedido (RESERVED -> RELEASED),
 *                    devolvendo as quantidades ao estoque disponível
 */
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public record PaymentFailedEvent(

        UUID orderId,

        UUID transactionId,

        /**
         * Motivo da falha retornado pelo gateway.
         * Exemplos:
         * - "card_declined" (cartão recusado)
         * - "insufficient_funds" (saldo insuficiente)
         * - "expired_card" (cartão vencido)
         * - "processing_error" (erro interno do gateway)
         */
        String reason,

        /**
         * Código de erro do gateway para mapeamento de mensagem
         * ao usuário no frontend.
         */
        String gatewayErrorCode,

        @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
        LocalDateTime failedAt

) {}