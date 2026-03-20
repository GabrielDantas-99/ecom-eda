package com.ecomeda.events.inventory;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public record StockReservedEvent(

        UUID orderId,

        UUID customerId,

        BigDecimal totalAmount,

        List<ReservationEvent> reservations,

        @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
        LocalDateTime reservedAt

) {

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record ReservationEvent(
            UUID productId,
            String sku,
            Integer quantity
    ) {}
}