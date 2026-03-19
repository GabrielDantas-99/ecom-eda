package com.ecomeda.order.dto.response;

import com.ecomeda.order.statemachine.OrderStatus;

import java.time.LocalDateTime;
import java.util.UUID;

public record OrderStatusHistoryResponse(
        UUID id,
        OrderStatus fromStatus,
        OrderStatus toStatus,
        String reason,
        LocalDateTime occurredAt
) {}