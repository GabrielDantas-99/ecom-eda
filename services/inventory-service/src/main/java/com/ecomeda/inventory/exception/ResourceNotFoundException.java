package com.ecomeda.inventory.exception;

public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String message) { super(message); }
    public static ResourceNotFoundException inventory(Object id) {
        return new ResourceNotFoundException("Estoque não encontrado: " + id);
    }
}