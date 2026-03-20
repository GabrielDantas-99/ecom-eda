package com.ecomeda.payment.gateway;

import com.stripe.Stripe;
import com.stripe.exception.StripeException;
import com.stripe.model.PaymentIntent;
import com.stripe.param.PaymentIntentCreateParams;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.UUID;

@Slf4j
@Component
@Profile("prod")
public class StripeGateway implements PaymentGateway {

    @Value("${stripe.secret-key}")
    private String secretKey;

    @Override
    public PaymentResult charge(UUID orderId, UUID customerId,
                                BigDecimal amount, String currency) {

        Stripe.apiKey = secretKey;

        long amountInCents = amount.multiply(new BigDecimal("100")).longValue();

        try {
            PaymentIntentCreateParams params = PaymentIntentCreateParams.builder()
                    .setAmount(amountInCents)
                    .setCurrency(currency.toLowerCase())
                    .setConfirm(true)
                    .setAutomaticPaymentMethods(
                            PaymentIntentCreateParams.AutomaticPaymentMethods.builder()
                                    .setEnabled(true)
                                    .setAllowRedirects(
                                            PaymentIntentCreateParams
                                                    .AutomaticPaymentMethods
                                                    .AllowRedirects.NEVER)
                                    .build()
                    )
                    .putMetadata("order_id", orderId.toString())
                    .putMetadata("customer_id", customerId.toString())
                    .build();

            PaymentIntent intent = PaymentIntent.create(
                    params,
                    com.stripe.net.RequestOptions.builder()
                            .setIdempotencyKey(orderId.toString())
                            .build()
            );

            log.info("Stripe PaymentIntent criado. orderId={}, intentId={}, status={}",
                    orderId, intent.getId(), intent.getStatus());

            return PaymentResult.success(intent.getId(), intent.toJson());

        } catch (StripeException e) {
            log.error("Stripe error. orderId={}, code={}, message={}",
                    orderId, e.getCode(), e.getMessage());
            return PaymentResult.failure(e.getCode(), e.getMessage());
        }
    }
}