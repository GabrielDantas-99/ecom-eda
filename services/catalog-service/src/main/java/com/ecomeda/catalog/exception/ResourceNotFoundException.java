package com.ecomeda.catalog.exception;

public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }

    public static ResourceNotFoundException product(Object id) {
        return new ResourceNotFoundException("Produto não encontrado: " + id);
    }

    public static ResourceNotFoundException category(Object id) {
        return new ResourceNotFoundException("Categoria não encontrada: " + id);
    }
}