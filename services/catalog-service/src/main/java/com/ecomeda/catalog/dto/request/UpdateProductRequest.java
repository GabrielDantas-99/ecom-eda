package com.ecomeda.catalog.dto.request;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.util.UUID;

public record UpdateProductRequest(

        @Size(min = 2, max = 200, message = "Nome deve ter entre 2 e 200 caracteres")
        String name,

        @Size(max = 5000, message = "Descrição deve ter no máximo 5000 caracteres")
        String description,

        @DecimalMin(value = "0.01", message = "Preço deve ser maior que zero")
        @Digits(integer = 8, fraction = 2, message = "Preço inválido")
        BigDecimal price,

        @Size(max = 500)
        String imageUrl,

        UUID categoryId

) {}