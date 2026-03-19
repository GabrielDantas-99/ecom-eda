package com.ecomeda.order.exception;

public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }

    public static ResourceNotFoundException order(Object id) {
        return new ResourceNotFoundException("Pedido não encontrado: " + id);
    }
}