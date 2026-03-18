package com.ecomeda.events.order;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Evento publicado pelo Order Service no tópico "order-placed".
 *
 * Representa a intenção de um cliente de comprar produtos.
 * É o evento que dispara todo o fluxo da Saga:
 *
 * OrderPlaced -> Inventory reserva -> Payment processa -> Order finaliza
 */
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public record OrderPlacedEvent(

    /**
     * ID único do pedido. Usado como chave de correlação
     * em todos os eventos subsequentes da Saga.
     */
    UUID orderId,

    /**
     * ID do cliente extraído do JWT pelo Order Service.
     * Nunca enviado diretamente pelo frontend.
     */
    UUID customerId,

    /**
     * Email do cliente para notificações.
     */
    String customerEmail,

    /**
     * Lista de itens do pedido.
     * O Inventory Service usará productId e quantity para reserva.
     */
    List<OrderItemEvent> items,

    /**
     * Valor total calculado pelo Order Service.
     * Nunca aceito do cliente (proteção contra manipulação de preço).
     */
    BigDecimal totalAmount,

    /**
     * Momento exato em que o pedido foi registrado.
     * ISO-8601 via @JsonFormat para garantir formato consistente.
     */
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss") LocalDateTime placedAt

) {

  /**
   * Evento aninhado que representa um item do pedido.
   *
   * É um Record dentro de um Record: o item só existe
   * no contexto do pedido, então o escopo aninhado
   * comunica essa relação de contenção.
   */
  @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
  public record OrderItemEvent(
      UUID productId,
      String sku,
      String productName,
      Integer quantity,
      BigDecimal unitPrice) {
  }
}