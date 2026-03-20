package com.ecomeda.payment.observability;

import com.ecomeda.payment.repository.PaymentTransactionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

@Component("paymentHealth")
@RequiredArgsConstructor
public class PaymentHealthIndicator implements HealthIndicator {

    private final PaymentTransactionRepository transactionRepository;

    @Override
    public Health health() {
        try {
            long transactionCount = transactionRepository.count();
            return Health.up()
                    .withDetail("transactions", transactionCount)
                    .build();
        } catch (Exception e) {
            return Health.down()
                    .withDetail("error", e.getMessage())
                    .build();
        }
    }
}