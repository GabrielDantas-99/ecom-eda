package com.ecomeda.payment.gateway;

import java.math.BigDecimal;
import java.util.UUID;

public interface PaymentGateway {

    /**
     * Processa uma cobrança.
     *
     * @param orderId    ID do pedido (usado como idempotency key no Stripe)
     * @param customerId ID do cliente
     * @param amount     valor a cobrar
     * @param currency   moeda (ex: "BRL")
     * @return resultado do processamento
     */
    PaymentResult charge(UUID orderId, UUID customerId,
                         BigDecimal amount, String currency);

    record PaymentResult(
            boolean success,
            String gatewayTransactionId,
            String gatewayResponse,
            String errorCode,
            String errorMessage
    ) {
        public static PaymentResult success(String transactionId, String response) {
            return new PaymentResult(true, transactionId, response, null, null);
        }

        public static PaymentResult failure(String errorCode, String errorMessage) {
            return new PaymentResult(false, null,
                    "{\"error\":\"" + errorMessage + "\"}", errorCode, errorMessage);
        }
    }
}