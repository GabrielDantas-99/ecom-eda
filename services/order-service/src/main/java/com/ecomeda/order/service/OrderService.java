package com.ecomeda.order.service;

import com.ecomeda.events.order.OrderPlacedEvent;
import com.ecomeda.order.dto.request.CreateOrderRequest;
import com.ecomeda.order.dto.response.OrderResponse;
import com.ecomeda.order.dto.response.OrderStatusHistoryResponse;
import com.ecomeda.order.entity.Order;
import com.ecomeda.order.entity.OrderItem;
import com.ecomeda.order.entity.OrderStatusHistory;
import com.ecomeda.order.exception.ResourceNotFoundException;
import com.ecomeda.order.kafka.OrderEventPublisher;
import com.ecomeda.order.repository.OrderRepository;
import com.ecomeda.order.repository.OrderStatusHistoryRepository;
import com.ecomeda.order.statemachine.OrderStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;
    private final OrderStatusHistoryRepository historyRepository;
    private final OrderEventPublisher eventPublisher;

    @Transactional
    public OrderResponse create(CreateOrderRequest request,
                                UUID customerId,
                                String customerEmail) {

        List<OrderItem> items = request.items().stream()
                .map(itemRequest -> OrderItem.builder()
                        .productId(itemRequest.productId())
                        .sku(itemRequest.sku())
                        .productName(itemRequest.productName())
                        .quantity(itemRequest.quantity())
                        .unitPrice(itemRequest.unitPrice())
                        .subtotal(itemRequest.unitPrice()
                                .multiply(BigDecimal.valueOf(itemRequest.quantity())))
                        .build())
                .toList();

        BigDecimal totalAmount = items.stream()
                .map(OrderItem::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Order order = Order.builder()
                .customerId(customerId)
                .customerEmail(customerEmail)
                .status(OrderStatus.PENDING)
                .totalAmount(totalAmount)
                .build();

        items.forEach(item -> {
            item.setOrder(order);
            order.getItems().add(item);
        });

        Order saved = orderRepository.save(order);

        // Registra o estado inicial no histórico
        historyRepository.save(OrderStatusHistory.builder()
                .orderId(saved.getId())
                .fromStatus(null)
                .toStatus(OrderStatus.PENDING)
                .reason("Pedido criado")
                .occurredAt(LocalDateTime.now())
                .build());

        // Publica evento Kafka após persistência bem-sucedida
        OrderPlacedEvent event = buildOrderPlacedEvent(saved);
        eventPublisher.publishOrderPlaced(event);

        log.info("Order created: id={}, customerId={}, total={}",
                saved.getId(), customerId, totalAmount);

        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public Page<OrderResponse> findByCustomer(UUID customerId, Pageable pageable) {
        return orderRepository
                .findByCustomerIdOrderByCreatedAtDesc(customerId, pageable)
                .map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public OrderResponse findByIdAndCustomer(UUID orderId, UUID customerId) {
        return orderRepository.findByIdAndCustomerId(orderId, customerId)
                .map(this::toResponse)
                .orElseThrow(() -> ResourceNotFoundException.order(orderId));
    }

    @Transactional(readOnly = true)
    public List<OrderStatusHistoryResponse> findHistory(UUID orderId, UUID customerId) {
        // Valida que o pedido pertence ao cliente antes de retornar o histórico
        orderRepository.findByIdAndCustomerId(orderId, customerId)
                .orElseThrow(() -> ResourceNotFoundException.order(orderId));

        return historyRepository.findByOrderIdOrderByOccurredAtAsc(orderId)
                .stream()
                .map(this::toHistoryResponse)
                .toList();
    }

    @Transactional
    public void updateStatus(UUID orderId, OrderStatus newStatus, String reason) {
        Order order = orderRepository.findByIdWithItems(orderId)
                .orElseThrow(() -> ResourceNotFoundException.order(orderId));

        OrderStatus previousStatus = order.getStatus();

        // transitionTo valida a transição via OrderStateMachine
        order.transitionTo(newStatus);
        orderRepository.save(order);

        historyRepository.save(OrderStatusHistory.builder()
                .orderId(orderId)
                .fromStatus(previousStatus)
                .toStatus(newStatus)
                .reason(reason)
                .occurredAt(LocalDateTime.now())
                .build());

        log.info("Order status updated: id={}, {} -> {}, reason={}",
                orderId, previousStatus, newStatus, reason);
    }

    private OrderPlacedEvent buildOrderPlacedEvent(Order order) {
        List<OrderPlacedEvent.OrderItemEvent> itemEvents = order.getItems().stream()
                .map(item -> new OrderPlacedEvent.OrderItemEvent(
                        item.getProductId(),
                        item.getSku(),
                        item.getProductName(),
                        item.getQuantity(),
                        item.getUnitPrice()
                ))
                .toList();

        return new OrderPlacedEvent(
                order.getId(),
                order.getCustomerId(),
                order.getCustomerEmail(),
                itemEvents,
                order.getTotalAmount(),
                LocalDateTime.now()
        );
    }

    private OrderResponse toResponse(Order order) {
        List<OrderResponse.OrderItemResponse> itemResponses = order.getItems().stream()
                .map(item -> new OrderResponse.OrderItemResponse(
                        item.getId(),
                        item.getProductId(),
                        item.getSku(),
                        item.getProductName(),
                        item.getQuantity(),
                        item.getUnitPrice(),
                        item.getSubtotal()
                ))
                .toList();

        return new OrderResponse(
                order.getId(),
                order.getCustomerId(),
                order.getCustomerEmail(),
                order.getStatus(),
                order.getTotalAmount(),
                itemResponses,
                order.getCreatedAt(),
                order.getUpdatedAt()
        );
    }

    private OrderStatusHistoryResponse toHistoryResponse(OrderStatusHistory history) {
        return new OrderStatusHistoryResponse(
                history.getId(),
                history.getFromStatus(),
                history.getToStatus(),
                history.getReason(),
                history.getOccurredAt()
        );
    }
}