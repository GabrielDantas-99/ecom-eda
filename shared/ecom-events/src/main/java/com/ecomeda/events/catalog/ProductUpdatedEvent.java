package com.ecomeda.events.catalog;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Evento publicado pelo Catalog Service no tópico "product-updated".
 *
 * Publicado sempre que o preço ou a descrição de um produto são alterados.
 *
 * Consumer atual: nenhum (extensível)
 *
 * Casos de uso futuros:
 * - Search Service: reindexar produto no Elasticsearch
 * - Notification Service: notificar usuários que têm o produto
 *   em wishlist quando o preço cair
 * - Analytics Service: registrar histórico de variação de preço
 */
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public record ProductUpdatedEvent(

        UUID productId,

        String sku,

        String name,

        /**
         * Preço anterior. Null se o produto acabou de ser criado
         * ou se apenas a descrição foi alterada.
         */
        BigDecimal oldPrice,

        /**
         * Novo preço após a atualização.
         */
        BigDecimal newPrice,

        /**
         * Indica se a atualização foi de preço, descrição ou ambos.
         * Permite que consumers filtrem reações por tipo de mudança.
         */
        UpdateType updateType,

        @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
        LocalDateTime updatedAt

) {

    /**
     * Tipo de atualização que disparou o evento.
     * PRICE: apenas o preço mudou
     * DESCRIPTION: apenas nome/descrição mudou
     * FULL: preço e descrição mudaram simultaneamente
     */
    public enum UpdateType {
        PRICE, DESCRIPTION, FULL
    }
}