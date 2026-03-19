package com.ecomeda.order.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.UUID;

public record CreateOrderRequest(

        @NotEmpty(message = "O pedido deve ter pelo menos um item")
        @Valid
        List<OrderItemRequest> items

) {

    public record OrderItemRequest(

            @NotNull(message = "productId é obrigatório")
            UUID productId,

            @NotNull(message = "SKU é obrigatório")
            String sku,

            @NotNull(message = "Nome do produto é obrigatório")
            String productName,

            @NotNull(message = "Quantidade é obrigatória")
            @Min(value = 1, message = "Quantidade deve ser maior que zero")
            Integer quantity,

            @NotNull(message = "Preço unitário é obrigatório")
            java.math.BigDecimal unitPrice

    ) {}
}