package com.ecomeda.order.statemachine;

import com.ecomeda.order.entity.OrderStatus;

import java.util.Map;
import java.util.Set;

public class OrderStateMachine {

    private static final Map<OrderStatus, Set<OrderStatus>> VALID_TRANSITIONS = Map.of(
            OrderStatus.PENDING,        Set.of(OrderStatus.STOCK_RESERVED, OrderStatus.CANCELED),
            OrderStatus.STOCK_RESERVED, Set.of(OrderStatus.PAID, OrderStatus.CANCELED)
    );

    /**
     * Valida e executa a transição de estado.
     *
     * @param current estado atual do pedido
     * @param next    estado desejado
     * @throws InvalidStateTransitionException se a transição for inválida
     */
    public static void transition(OrderStatus current, OrderStatus next) {
        Set<OrderStatus> allowed = VALID_TRANSITIONS.getOrDefault(current, Set.of());

        if (!allowed.contains(next)) {
            throw new InvalidStateTransitionException(
                    String.format(
                            "Transição inválida: %s -> %s. Transições permitidas de %s: %s",
                            current, next, current, allowed.isEmpty() ? "nenhuma (estado terminal)" : allowed
                    )
            );
        }
    }

    /**
     * Verifica se um estado é terminal (sem transições de saída).
     */
    public static boolean isTerminal(OrderStatus status) {
        return !VALID_TRANSITIONS.containsKey(status);
    }
}