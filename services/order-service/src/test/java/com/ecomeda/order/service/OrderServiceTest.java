package com.ecomeda.order.service;

import com.ecomeda.order.dto.request.CreateOrderRequest;
import com.ecomeda.order.dto.response.OrderResponse;
import com.ecomeda.order.entity.Order;
import com.ecomeda.order.entity.OrderItem;
import com.ecomeda.order.entity.OrderStatusHistory;
import com.ecomeda.order.exception.ResourceNotFoundException;
import com.ecomeda.order.kafka.OrderEventPublisher;
import com.ecomeda.order.repository.OrderRepository;
import com.ecomeda.order.repository.OrderStatusHistoryRepository;
import com.ecomeda.order.statemachine.InvalidStateTransitionException;
import com.ecomeda.order.statemachine.OrderStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock private OrderRepository orderRepository;
    @Mock private OrderStatusHistoryRepository historyRepository;
    @Mock private OrderEventPublisher eventPublisher;

    @InjectMocks
    private OrderService orderService;

    private UUID customerId;
    private UUID orderId;
    private Order pendingOrder;

    @BeforeEach
    void setUp() {
        customerId = UUID.randomUUID();
        orderId = UUID.randomUUID();

        OrderItem item = OrderItem.builder()
                .id(UUID.randomUUID())
                .productId(UUID.randomUUID())
                .sku("SKU-001")
                .productName("Produto Teste")
                .quantity(2)
                .unitPrice(new BigDecimal("100.00"))
                .subtotal(new BigDecimal("200.00"))
                .build();

        pendingOrder = Order.builder()
                .id(orderId)
                .customerId(customerId)
                .customerEmail("cliente@test.com")
                .status(OrderStatus.PENDING)
                .totalAmount(new BigDecimal("200.00"))
                .items(new ArrayList<>(List.of(item)))
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        item.setOrder(pendingOrder);
    }

    @Nested
    @DisplayName("create")
    class Create {

        @Test
        @DisplayName("deve criar pedido com totalAmount calculado e publicar evento")
        void shouldCreateOrder_withCalculatedTotal_andPublishEvent() {
            CreateOrderRequest request = new CreateOrderRequest(List.of(
                    new CreateOrderRequest.OrderItemRequest(
                            UUID.randomUUID(), "SKU-001", "Produto A", 2,
                            new BigDecimal("150.00")),
                    new CreateOrderRequest.OrderItemRequest(
                            UUID.randomUUID(), "SKU-002", "Produto B", 1,
                            new BigDecimal("50.00"))
            ));

            when(orderRepository.save(any(Order.class))).thenAnswer(inv -> {
                Order o = inv.getArgument(0);
                o.setId(UUID.randomUUID());
                o.setCreatedAt(LocalDateTime.now());
                o.setUpdatedAt(LocalDateTime.now());
                return o;
            });
            when(historyRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            OrderResponse response = orderService.create(request, customerId, "test@test.com");

            // Total: (2 * 150) + (1 * 50) = 350
            assertThat(response.totalAmount()).isEqualByComparingTo("350.00");
            assertThat(response.status()).isEqualTo(OrderStatus.PENDING);
            assertThat(response.items()).hasSize(2);

            verify(orderRepository).save(any(Order.class));
            verify(historyRepository).save(any(OrderStatusHistory.class));
            verify(eventPublisher).publishOrderPlaced(any());
        }
    }

    @Nested
    @DisplayName("updateStatus")
    class UpdateStatus {

        @Test
        @DisplayName("deve atualizar status de PENDING para STOCK_RESERVED")
        void shouldUpdateStatus_pendingToStockReserved() {
            when(orderRepository.findByIdWithItems(orderId))
                    .thenReturn(Optional.of(pendingOrder));
            when(orderRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
            when(historyRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            orderService.updateStatus(orderId, OrderStatus.STOCK_RESERVED, "StockReserved event");

            assertThat(pendingOrder.getStatus()).isEqualTo(OrderStatus.STOCK_RESERVED);
            verify(historyRepository).save(any(OrderStatusHistory.class));
        }

        @Test
        @DisplayName("deve lançar InvalidStateTransitionException para transição inválida")
        void shouldThrow_forInvalidTransition() {
            pendingOrder = Order.builder()
                    .id(orderId).customerId(customerId)
                    .status(OrderStatus.PAID)
                    .totalAmount(new BigDecimal("200.00"))
                    .items(new ArrayList<>()).build();

            when(orderRepository.findByIdWithItems(orderId))
                    .thenReturn(Optional.of(pendingOrder));

            assertThatThrownBy(() ->
                    orderService.updateStatus(orderId, OrderStatus.PENDING, "test"))
                    .isInstanceOf(InvalidStateTransitionException.class);

            verify(orderRepository, never()).save(any());
        }

        @Test
        @DisplayName("deve lançar ResourceNotFoundException para pedido inexistente")
        void shouldThrow_whenOrderNotFound() {
            when(orderRepository.findByIdWithItems(orderId))
                    .thenReturn(Optional.empty());

            assertThatThrownBy(() ->
                    orderService.updateStatus(orderId, OrderStatus.STOCK_RESERVED, "test"))
                    .isInstanceOf(ResourceNotFoundException.class);
        }
    }
}