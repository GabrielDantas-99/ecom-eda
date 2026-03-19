package com.ecomeda.order.controller;

import com.ecomeda.order.dto.request.CreateOrderRequest;
import com.ecomeda.order.dto.response.OrderResponse;
import com.ecomeda.order.dto.response.OrderStatusHistoryResponse;
import com.ecomeda.order.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    @PostMapping
    public ResponseEntity<OrderResponse> create(
            @Valid @RequestBody CreateOrderRequest request,
            @RequestHeader(name = "X-Customer-Id", defaultValue = "00000000-0000-0000-0000-000000000001")
            UUID customerId,
            @RequestHeader(name = "X-Customer-Email", defaultValue = "dev@ecomeda.com")
            String customerEmail) {

        OrderResponse response = orderService.create(request, customerId, customerEmail);
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(response);
    }

    @GetMapping
    public ResponseEntity<Page<OrderResponse>> findAll(
            @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC)
            Pageable pageable,
            @RequestHeader(name = "X-Customer-Id", defaultValue = "00000000-0000-0000-0000-000000000001")
            UUID customerId) {

        return ResponseEntity.ok(orderService.findByCustomer(customerId, pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<OrderResponse> findById(
            @PathVariable UUID id,
            @RequestHeader(name = "X-Customer-Id", defaultValue = "00000000-0000-0000-0000-000000000001")
            UUID customerId) {

        return ResponseEntity.ok(orderService.findByIdAndCustomer(id, customerId));
    }

    @GetMapping("/{id}/history")
    public ResponseEntity<List<OrderStatusHistoryResponse>> getHistory(
            @PathVariable UUID id,
            @RequestHeader(name = "X-Customer-Id", defaultValue = "00000000-0000-0000-0000-000000000001")
            UUID customerId) {

        return ResponseEntity.ok(orderService.findHistory(id, customerId));
    }
}