package com.ecomeda.payment.dto.response;

import com.ecomeda.payment.entity.PaymentTransaction;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record PaymentResponse(
        UUID id,
        UUID orderId,
        UUID customerId,
        BigDecimal amount,
        String currency,
        PaymentTransaction.PaymentStatus status,
        String gatewayTransactionId,
        String failureReason,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {}