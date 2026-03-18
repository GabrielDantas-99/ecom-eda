package com.ecomeda.catalog.dto.response;

import java.time.LocalDateTime;
import java.util.UUID;

public record CategoryResponse(
        UUID id,
        String name,
        String slug,
        LocalDateTime createdAt
) {}