package com.ecomeda.inventory.service;

import com.ecomeda.events.order.OrderPlacedEvent;
import com.ecomeda.inventory.entity.InventoryItem;
import com.ecomeda.inventory.entity.StockReservation;
import com.ecomeda.inventory.kafka.InventoryEventPublisher;
import com.ecomeda.inventory.repository.InventoryItemRepository;
import com.ecomeda.inventory.repository.StockReservationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InventoryServiceTest {

    @Mock private InventoryItemRepository inventoryItemRepository;
    @Mock private StockReservationRepository reservationRepository;
    @Mock private InventoryEventPublisher eventPublisher;

    @InjectMocks
    private InventoryService inventoryService;

    private UUID orderId;
    private UUID productId;
    private InventoryItem inventoryItem;

    @BeforeEach
    void setUp() {
        orderId = UUID.randomUUID();
        productId = UUID.randomUUID();

        inventoryItem = InventoryItem.builder()
                .id(UUID.randomUUID())
                .productId(productId)
                .sku("SKU-001")
                .totalQuantity(10)
                .reservedQuantity(0)
                .build();
    }

    private OrderPlacedEvent buildEvent(int quantity) {
        return new OrderPlacedEvent(
                orderId, UUID.randomUUID(), "test@test.com",
                List.of(new OrderPlacedEvent.OrderItemEvent(
                        productId, "SKU-001", "Produto Teste",
                        quantity, new BigDecimal("100.00"))),
                new BigDecimal("100.00"),
                LocalDateTime.now()
        );
    }

    @Nested
    @DisplayName("processOrderPlaced")
    class ProcessOrderPlaced {

        @Test
        @DisplayName("deve reservar estoque e publicar StockReserved quando disponível")
        void shouldReserveStock_andPublishStockReserved() {
            when(reservationRepository.existsByOrderId(orderId)).thenReturn(false);
            when(inventoryItemRepository.findAllBySkuInForUpdate(anyList()))
                    .thenReturn(List.of(inventoryItem));
            when(inventoryItemRepository.save(any())).thenReturn(inventoryItem);
            when(reservationRepository.save(any())).thenAnswer(i -> i.getArgument(0));

            inventoryService.processOrderPlaced(buildEvent(3));

            assertThat(inventoryItem.getReservedQuantity()).isEqualTo(3);
            assertThat(inventoryItem.getAvailableQuantity()).isEqualTo(7);
            verify(eventPublisher).publishStockReserved(any());
            verify(eventPublisher, never()).publishStockFailed(any());
        }

        @Test
        @DisplayName("deve publicar StockFailed quando estoque insuficiente")
        void shouldPublishStockFailed_whenInsufficientStock() {
            when(reservationRepository.existsByOrderId(orderId)).thenReturn(false);
            when(inventoryItemRepository.findAllBySkuInForUpdate(anyList()))
                    .thenReturn(List.of(inventoryItem));

            // Solicita 15, disponível é 10
            inventoryService.processOrderPlaced(buildEvent(15));

            verify(eventPublisher).publishStockFailed(any());
            verify(eventPublisher, never()).publishStockReserved(any());
            verify(reservationRepository, never()).save(any());
        }

        @Test
        @DisplayName("deve ignorar OrderPlaced duplicado (idempotência)")
        void shouldIgnoreDuplicate_whenAlreadyProcessed() {
            when(reservationRepository.existsByOrderId(orderId)).thenReturn(true);

            inventoryService.processOrderPlaced(buildEvent(3));

            verify(inventoryItemRepository, never()).findAllBySkuInForUpdate(any());
            verify(eventPublisher, never()).publishStockReserved(any());
        }

        @Test
        @DisplayName("deve publicar StockFailed quando SKU não existe no estoque")
        void shouldPublishStockFailed_whenSkuNotFound() {
            when(reservationRepository.existsByOrderId(orderId)).thenReturn(false);
            // Retorna lista vazia: SKU não cadastrado no estoque
            when(inventoryItemRepository.findAllBySkuInForUpdate(anyList()))
                    .thenReturn(List.of());

            inventoryService.processOrderPlaced(buildEvent(1));

            ArgumentCaptor<?> captor = ArgumentCaptor.forClass(
                    com.ecomeda.events.inventory.StockFailedEvent.class);
            verify(eventPublisher).publishStockFailed(
                    (com.ecomeda.events.inventory.StockFailedEvent) captor.capture());
        }
    }

    @Nested
    @DisplayName("releaseReservations")
    class ReleaseReservations {

        @Test
        @DisplayName("deve liberar reservas e devolver ao estoque disponível")
        void shouldReleaseReservations() {
            inventoryItem.setReservedQuantity(3);

            StockReservation reservation = StockReservation.builder()
                    .id(UUID.randomUUID()).orderId(orderId)
                    .productId(productId).sku("SKU-001").quantity(3)
                    .status(StockReservation.ReservationStatus.RESERVED)
                    .createdAt(LocalDateTime.now()).updatedAt(LocalDateTime.now())
                    .build();

            when(reservationRepository.findByOrderIdAndStatus(
                    orderId, StockReservation.ReservationStatus.RESERVED))
                    .thenReturn(List.of(reservation));
            when(inventoryItemRepository.findBySku("SKU-001"))
                    .thenReturn(java.util.Optional.of(inventoryItem));
            when(inventoryItemRepository.save(any())).thenReturn(inventoryItem);
            when(reservationRepository.save(any())).thenAnswer(i -> i.getArgument(0));

            inventoryService.releaseReservations(orderId);

            assertThat(inventoryItem.getReservedQuantity()).isEqualTo(0);
            assertThat(reservation.getStatus())
                    .isEqualTo(StockReservation.ReservationStatus.RELEASED);
        }
    }

    @Nested
    @DisplayName("confirmReservations")
    class ConfirmReservations {

        @Test
        @DisplayName("deve confirmar reservas e deduzir do estoque total")
        void shouldConfirmReservations() {
            inventoryItem.setReservedQuantity(3);

            StockReservation reservation = StockReservation.builder()
                    .id(UUID.randomUUID()).orderId(orderId)
                    .productId(productId).sku("SKU-001").quantity(3)
                    .status(StockReservation.ReservationStatus.RESERVED)
                    .createdAt(LocalDateTime.now()).updatedAt(LocalDateTime.now())
                    .build();

            when(reservationRepository.findByOrderIdAndStatus(
                    orderId, StockReservation.ReservationStatus.RESERVED))
                    .thenReturn(List.of(reservation));
            when(inventoryItemRepository.findBySku("SKU-001"))
                    .thenReturn(java.util.Optional.of(inventoryItem));
            when(inventoryItemRepository.save(any())).thenReturn(inventoryItem);
            when(reservationRepository.save(any())).thenAnswer(i -> i.getArgument(0));

            inventoryService.confirmReservations(orderId);

            assertThat(inventoryItem.getTotalQuantity()).isEqualTo(7);
            assertThat(inventoryItem.getReservedQuantity()).isEqualTo(0);
            assertThat(reservation.getStatus())
                    .isEqualTo(StockReservation.ReservationStatus.CONFIRMED);
        }
    }
}