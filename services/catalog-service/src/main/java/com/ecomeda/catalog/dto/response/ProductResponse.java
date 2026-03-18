package com.ecomeda.catalog.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record ProductResponse(
        UUID id,
        String sku,
        String name,
        String description,
        BigDecimal price,
        String imageUrl,
        UUID categoryId,
        String categoryName,
        Boolean active,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {}