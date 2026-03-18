package com.ecomeda.events.inventory;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Evento publicado pelo Inventory Service no tópico "stock-reserved".
 *
 * Indica que o estoque foi reservado com sucesso para todos os itens
 * do pedido. Dispara o próximo passo da Saga: processamento do pagamento.
 *
 * Consumer: Payment Service
 */
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public record StockReservedEvent(

        UUID orderId,

        UUID customerId,

        /**
         * Lista de reservas criadas. Cada reserva mapeia um SKU
         * à quantidade bloqueada no estoque.
         */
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