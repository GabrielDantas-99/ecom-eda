package com.ecomeda.payment.exception;

public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String message) { super(message); }
    public static ResourceNotFoundException payment(Object id) {
        return new ResourceNotFoundException("Pagamento não encontrado: " + id);
    }
}