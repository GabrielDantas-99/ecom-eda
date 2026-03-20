package com.ecomeda.inventory.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record CreateInventoryRequest(

        @NotNull(message = "productId é obrigatório")
        UUID productId,

        @NotNull(message = "SKU é obrigatório")
        String sku,

        @NotNull(message = "Quantidade é obrigatória")
        @Min(value = 0, message = "Quantidade não pode ser negativa")
        Integer totalQuantity

) {}