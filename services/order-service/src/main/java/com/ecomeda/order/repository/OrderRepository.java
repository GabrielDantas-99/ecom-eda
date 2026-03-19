package com.ecomeda.order.repository;

import com.ecomeda.order.entity.Order;
import com.ecomeda.order.entity.OrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface OrderRepository extends JpaRepository<Order, UUID> {

    // Pedidos de um cliente específico com paginação
    Page<Order> findByCustomerIdOrderByCreatedAtDesc(UUID customerId, Pageable pageable);

    // Busca pedido com itens carregados (evita N+1 ao exibir detalhe)
    @Query("SELECT o FROM Order o JOIN FETCH o.items WHERE o.id = :id")
    Optional<Order> findByIdWithItems(@Param("id") UUID id);

    // Busca pedido com histórico de status
    @Query("SELECT o FROM Order o JOIN FETCH o.statusHistory WHERE o.id = :id")
    Optional<Order> findByIdWithHistory(@Param("id") UUID id);

    // Verifica se pedido pertence ao cliente (para autorização)
    boolean existsByIdAndCustomerId(UUID id, UUID customerId);
}