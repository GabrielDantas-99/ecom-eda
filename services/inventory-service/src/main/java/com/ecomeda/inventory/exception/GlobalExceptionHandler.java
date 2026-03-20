package com.ecomeda.inventory.exception;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.net.URI;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleValidation(MethodArgumentNotValidException ex) {
        Map<String, String> errors = new HashMap<>();
        for (FieldError e : ex.getBindingResult().getFieldErrors()) {
            errors.put(e.getField(), e.getDefaultMessage());
        }
        ProblemDetail p = ProblemDetail.forStatus(HttpStatus.BAD_REQUEST);
        p.setType(URI.create("https://ecomeda.com/errors/validation-error"));
        p.setTitle("Erro de validação");
        p.setDetail("Um ou mais campos são inválidos");
        p.setProperty("errors", errors);
        p.setProperty("timestamp", Instant.now());
        return p;
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ProblemDetail handleNotReadable(HttpMessageNotReadableException ex) {
        ProblemDetail p = ProblemDetail.forStatus(HttpStatus.BAD_REQUEST);
        p.setType(URI.create("https://ecomeda.com/errors/invalid-request"));
        p.setTitle("Requisição inválida");
        p.setDetail("O corpo da requisição está malformado.");
        p.setProperty("timestamp", Instant.now());
        return p;
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public ProblemDetail handleNotFound(ResourceNotFoundException ex) {
        ProblemDetail p = ProblemDetail.forStatus(HttpStatus.NOT_FOUND);
        p.setType(URI.create("https://ecomeda.com/errors/not-found"));
        p.setTitle("Recurso não encontrado");
        p.setDetail(ex.getMessage());
        p.setProperty("timestamp", Instant.now());
        log.warn("Not found: {}", ex.getMessage());
        return p;
    }

    @ExceptionHandler(Exception.class)
    public ProblemDetail handleGeneric(Exception ex) {
        ProblemDetail p = ProblemDetail.forStatus(HttpStatus.INTERNAL_SERVER_ERROR);
        p.setType(URI.create("https://ecomeda.com/errors/internal-error"));
        p.setTitle("Erro interno");
        p.setDetail("Ocorreu um erro inesperado. Tente novamente mais tarde.");
        p.setProperty("timestamp", Instant.now());
        log.error("Unhandled exception: {}", ex.getMessage(), ex);
        return p;
    }
}