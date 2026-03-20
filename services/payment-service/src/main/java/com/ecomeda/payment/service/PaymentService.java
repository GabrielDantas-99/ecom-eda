package com.ecomeda.payment.service;

import com.ecomeda.events.inventory.StockReservedEvent;
import com.ecomeda.events.payment.PaymentConfirmedEvent;
import com.ecomeda.events.payment.PaymentFailedEvent;
import com.ecomeda.payment.dto.response.PaymentResponse;
import com.ecomeda.payment.entity.PaymentTransaction;
import com.ecomeda.payment.exception.ResourceNotFoundException;
import com.ecomeda.payment.gateway.PaymentGateway;
import com.ecomeda.payment.kafka.PaymentEventPublisher;
import com.ecomeda.payment.repository.PaymentTransactionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentTransactionRepository transactionRepository;
    private final PaymentGateway paymentGateway;
    private final PaymentEventPublisher eventPublisher;

    @Transactional(readOnly = true)
    public PaymentResponse findByOrderId(UUID orderId) {
        return transactionRepository.findByOrderId(orderId)
                .map(this::toResponse)
                .orElseThrow(() -> ResourceNotFoundException.payment(orderId));
    }

    /**
     * Processa o pagamento ao receber StockReservedEvent.
     *
     * Fluxo:
     * 1. Verifica idempotência: se já existe transação para o orderId, ignora
     * 2. Cria transação com status PENDING
     * 3. Atualiza para PROCESSING antes de chamar o gateway
     *    (protege contra crash entre a chamada e a atualização)
     * 4. Chama o gateway de pagamento
     * 5. Atualiza status baseado no resultado
     * 6. Publica PaymentConfirmed ou PaymentFailed
     *
     * Dupla camada de idempotência:
     * - Verificação via existsByOrderId (evita trabalho desnecessário)
     * - Constraint UNIQUE no banco (protege contra race conditions)
     */
    @Transactional
    public void processPayment(StockReservedEvent event) {
        UUID orderId = event.orderId();

        // Camada 1: verificação na aplicação
        if (transactionRepository.existsByOrderId(orderId)) {
            log.warn("Pagamento já processado para orderId={}. Ignorando.", orderId);
            return;
        }

        // Cria a transação em PENDING
        PaymentTransaction transaction = PaymentTransaction.builder()
                .orderId(orderId)
                .customerId(event.customerId())
                .amount(event.totalAmount())
                .currency("BRL")
                .status(PaymentTransaction.PaymentStatus.PENDING)
                .build();

        transaction = transactionRepository.save(transaction);
        log.info("Transação criada. orderId={}, transactionId={}", orderId, transaction.getId());

        // Atualiza para PROCESSING antes de chamar o gateway
        // Se a aplicação cair aqui, a transação fica em PROCESSING
        // indicando que uma tentativa estava em curso
        transaction.setStatus(PaymentTransaction.PaymentStatus.PROCESSING);
        transactionRepository.save(transaction);

        // Chama o gateway (Stripe real em prod, simulado em dev)
        PaymentGateway.PaymentResult result = paymentGateway.charge(
                orderId,
                event.customerId(),
                transaction.getAmount(),
                transaction.getCurrency()
        );

        if (result.success()) {
            transaction.setStatus(PaymentTransaction.PaymentStatus.CONFIRMED);
            transaction.setGatewayTransactionId(result.gatewayTransactionId());
            transaction.setGatewayResponse(result.gatewayResponse());
            transactionRepository.save(transaction);

            log.info("Pagamento confirmado. orderId={}, gatewayId={}",
                    orderId, result.gatewayTransactionId());

            eventPublisher.publishPaymentConfirmed(new PaymentConfirmedEvent(
                    orderId,
                    transaction.getId(),
                    result.gatewayTransactionId(),
                    transaction.getAmount(),
                    transaction.getCurrency(),
                    LocalDateTime.now()
            ));

        } else {
            transaction.setStatus(PaymentTransaction.PaymentStatus.FAILED);
            transaction.setGatewayResponse(result.gatewayResponse());
            transaction.setFailureReason(result.errorMessage());
            transactionRepository.save(transaction);

            log.warn("Pagamento recusado. orderId={}, errorCode={}, reason={}",
                    orderId, result.errorCode(), result.errorMessage());

            eventPublisher.publishPaymentFailed(new PaymentFailedEvent(
                    orderId,
                    transaction.getId(),
                    result.errorMessage(),
                    result.errorCode(),
                    LocalDateTime.now()
            ));
        }
    }

    private PaymentResponse toResponse(PaymentTransaction t) {
        return new PaymentResponse(
                t.getId(), t.getOrderId(), t.getCustomerId(),
                t.getAmount(), t.getCurrency(), t.getStatus(),
                t.getGatewayTransactionId(), t.getFailureReason(),
                t.getCreatedAt(), t.getUpdatedAt()
        );
    }
}