package com.ecomeda.inventory.service;

import com.ecomeda.events.inventory.StockFailedEvent;
import com.ecomeda.events.inventory.StockReservedEvent;
import com.ecomeda.events.order.OrderPlacedEvent;
import com.ecomeda.inventory.dto.request.CreateInventoryRequest;
import com.ecomeda.inventory.dto.request.UpdateInventoryRequest;
import com.ecomeda.inventory.dto.response.InventoryResponse;
import com.ecomeda.inventory.entity.InventoryItem;
import com.ecomeda.inventory.entity.StockReservation;
import com.ecomeda.inventory.exception.ResourceNotFoundException;
import com.ecomeda.inventory.kafka.InventoryEventPublisher;
import com.ecomeda.inventory.repository.InventoryItemRepository;
import com.ecomeda.inventory.repository.StockReservationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class InventoryService {

    private final InventoryItemRepository inventoryItemRepository;
    private final StockReservationRepository reservationRepository;
    private final InventoryEventPublisher eventPublisher;

    @Transactional(readOnly = true)
    public InventoryResponse findByProductId(UUID productId) {
        return inventoryItemRepository.findByProductId(productId)
                .map(this::toResponse)
                .orElseThrow(() -> ResourceNotFoundException.inventory(productId));
    }

    @Transactional
    public InventoryResponse create(CreateInventoryRequest request) {
        InventoryItem item = InventoryItem.builder()
                .productId(request.productId())
                .sku(request.sku())
                .totalQuantity(request.totalQuantity())
                .reservedQuantity(0)
                .build();
        return toResponse(inventoryItemRepository.save(item));
    }

    @Transactional
    public InventoryResponse update(UUID productId, UpdateInventoryRequest request) {
        InventoryItem item = inventoryItemRepository.findByProductId(productId)
                .orElseThrow(() -> ResourceNotFoundException.inventory(productId));
        item.setTotalQuantity(request.totalQuantity());
        return toResponse(inventoryItemRepository.save(item));
    }

    @Transactional
    public void processOrderPlaced(OrderPlacedEvent event) {
        UUID orderId = event.orderId();

        if (reservationRepository.existsByOrderId(orderId)) {
            log.warn("OrderPlaced já processado. orderId={}", orderId);
            return;
        }

        List<String> skus = event.items().stream()
                .map(OrderPlacedEvent.OrderItemEvent::sku)
                .toList();

        List<InventoryItem> lockedItems =
                inventoryItemRepository.findAllBySkuInForUpdate(skus);

        Map<String, InventoryItem> itemBySku = lockedItems.stream()
                .collect(Collectors.toMap(InventoryItem::getSku, Function.identity()));

        List<String> failedSkus = new ArrayList<>();
        for (OrderPlacedEvent.OrderItemEvent orderItem : event.items()) {
            InventoryItem inventoryItem = itemBySku.get(orderItem.sku());
            if (inventoryItem == null ||
                    inventoryItem.getAvailableQuantity() < orderItem.quantity()) {
                failedSkus.add(orderItem.sku());
            }
        }

        if (!failedSkus.isEmpty()) {
            String reason = "Estoque insuficiente para SKUs: " + failedSkus;
            log.warn("Reserva falhou. orderId={}, reason={}", orderId, reason);

            eventPublisher.publishStockFailed(new StockFailedEvent(
                    orderId, reason, failedSkus, LocalDateTime.now()
            ));
            return;
        }

        List<StockReservedEvent.ReservationEvent> reservationEvents = new ArrayList<>();

        for (OrderPlacedEvent.OrderItemEvent orderItem : event.items()) {
            InventoryItem inventoryItem = itemBySku.get(orderItem.sku());
            inventoryItem.reserve(orderItem.quantity());
            inventoryItemRepository.save(inventoryItem);

            reservationRepository.save(StockReservation.builder()
                    .orderId(orderId)
                    .productId(orderItem.productId())
                    .sku(orderItem.sku())
                    .quantity(orderItem.quantity())
                    .status(StockReservation.ReservationStatus.RESERVED)
                    .createdAt(LocalDateTime.now())
                    .updatedAt(LocalDateTime.now())
                    .build());

            reservationEvents.add(new StockReservedEvent.ReservationEvent(
                    orderItem.productId(), orderItem.sku(), orderItem.quantity()
            ));
        }

        log.info("Estoque reservado. orderId={}, itens={}", orderId, skus);

        eventPublisher.publishStockReserved(new StockReservedEvent(
                orderId, event.customerId(), event.totalAmount(),
                reservationEvents, LocalDateTime.now()
        ));
    }

    @Transactional
    public void releaseReservations(UUID orderId) {
        List<StockReservation> reservations = reservationRepository
                .findByOrderIdAndStatus(orderId, StockReservation.ReservationStatus.RESERVED);

        if (reservations.isEmpty()) {
            log.warn("Nenhuma reserva RESERVED encontrada para liberar. orderId={}", orderId);
            return;
        }

        for (StockReservation reservation : reservations) {
            inventoryItemRepository.findBySku(reservation.getSku())
                    .ifPresent(item -> {
                        item.release(reservation.getQuantity());
                        inventoryItemRepository.save(item);
                    });

            reservation.setStatus(StockReservation.ReservationStatus.RELEASED);
            reservation.setUpdatedAt(LocalDateTime.now());
            reservationRepository.save(reservation);
        }

        log.info("Reservas liberadas. orderId={}, quantidade={}", orderId, reservations.size());
    }

    @Transactional
    public void confirmReservations(UUID orderId) {
        List<StockReservation> reservations = reservationRepository
                .findByOrderIdAndStatus(orderId, StockReservation.ReservationStatus.RESERVED);

        if (reservations.isEmpty()) {
            log.warn("Nenhuma reserva RESERVED encontrada para confirmar. orderId={}", orderId);
            return;
        }

        for (StockReservation reservation : reservations) {
            inventoryItemRepository.findBySku(reservation.getSku())
                    .ifPresent(item -> {
                        item.confirm(reservation.getQuantity());
                        inventoryItemRepository.save(item);
                    });

            reservation.setStatus(StockReservation.ReservationStatus.CONFIRMED);
            reservation.setUpdatedAt(LocalDateTime.now());
            reservationRepository.save(reservation);
        }

        log.info("Reservas confirmadas. orderId={}, quantidade={}", orderId, reservations.size());
    }

    private InventoryResponse toResponse(InventoryItem item) {
        return new InventoryResponse(
                item.getId(),
                item.getProductId(),
                item.getSku(),
                item.getTotalQuantity(),
                item.getReservedQuantity(),
                item.getAvailableQuantity(),
                item.getUpdatedAt()
        );
    }
}