package com.ecomeda.events.inventory;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Evento publicado pelo Inventory Service no tópico "stock-failed".
 *
 * Indica que a reserva de estoque falhou para um ou mais itens do pedido.
 * Dispara a transação compensatória da Saga: cancelamento do pedido.
 *
 * Consumer: Order Service
 */
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public record StockFailedEvent(

        UUID orderId,

        /**
         * Motivo da falha em linguagem técnica.
         * Ex: "Insufficient stock for SKUs: [SKU-001, SKU-003]"
         */
        String reason,

        /**
         * SKUs específicos que não tinham estoque suficiente.
         * Permite ao frontend exibir mensagem precisa ao usuário.
         */
        List<String> failedSkus,

        @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
        LocalDateTime failedAt

) {}