package com.ecomeda.inventory.repository;

import com.ecomeda.inventory.entity.StockReservation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface StockReservationRepository extends JpaRepository<StockReservation, UUID> {

    List<StockReservation> findByOrderId(UUID orderId);

    List<StockReservation> findByOrderIdAndStatus(
            UUID orderId, StockReservation.ReservationStatus status);

    boolean existsByOrderId(UUID orderId);
}