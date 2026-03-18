package com.ecomeda.catalog.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateCategoryRequest(

        @NotBlank(message = "Nome da categoria é obrigatório")
        @Size(min = 2, max = 100, message = "Nome deve ter entre 2 e 100 caracteres")
        String name,

        @NotBlank(message = "Slug é obrigatório")
        @Size(min = 2, max = 100, message = "Slug deve ter entre 2 e 100 caracteres")
        String slug

) {}