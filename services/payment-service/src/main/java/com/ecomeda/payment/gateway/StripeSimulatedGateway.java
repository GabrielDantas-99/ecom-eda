package com.ecomeda.payment.gateway;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.UUID;

@Slf4j
@Component
@Profile("dev")
public class StripeSimulatedGateway implements PaymentGateway {

    @Override
    public PaymentResult charge(UUID orderId, UUID customerId,
                                BigDecimal amount, String currency) {

        log.info("[SIMULADO] Processando pagamento. orderId={}, amount={} {}",
                orderId, amount, currency);

        // Simula falha para valores terminando em .01
        if (amount.scale() >= 2 &&
                amount.remainder(BigDecimal.ONE)
                        .multiply(new BigDecimal("100"))
                        .intValue() == 1) {

            log.warn("[SIMULADO] Pagamento recusado. orderId={}", orderId);
            return PaymentResult.failure("card_declined", "Your card was declined.");
        }

        String fakeTransactionId = "pi_simulated_" + UUID.randomUUID()
                .toString().replace("-", "").substring(0, 20);

        String fakeResponse = String.format(
                "{\"id\":\"%s\",\"status\":\"succeeded\",\"amount\":%s,\"currency\":\"%s\"}",
                fakeTransactionId,
                amount.multiply(new BigDecimal("100")).intValue(),
                currency.toLowerCase()
        );

        log.info("[SIMULADO] Pagamento aprovado. orderId={}, transactionId={}",
                orderId, fakeTransactionId);

        return PaymentResult.success(fakeTransactionId, fakeResponse);
    }
}