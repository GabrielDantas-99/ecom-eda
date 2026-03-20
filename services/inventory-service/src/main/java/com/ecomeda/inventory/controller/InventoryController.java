package com.ecomeda.inventory.controller;

import com.ecomeda.inventory.dto.request.CreateInventoryRequest;
import com.ecomeda.inventory.dto.request.UpdateInventoryRequest;
import com.ecomeda.inventory.dto.response.InventoryResponse;
import com.ecomeda.inventory.service.InventoryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/inventory")
@RequiredArgsConstructor
public class InventoryController {

    private final InventoryService inventoryService;

    @GetMapping("/{productId}")
    public ResponseEntity<InventoryResponse> findByProductId(
            @PathVariable UUID productId) {
        return ResponseEntity.ok(inventoryService.findByProductId(productId));
    }

    @PostMapping
    public ResponseEntity<InventoryResponse> create(
            @Valid @RequestBody CreateInventoryRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(inventoryService.create(request));
    }

    @PutMapping("/{productId}")
    public ResponseEntity<InventoryResponse> update(
            @PathVariable UUID productId,
            @Valid @RequestBody UpdateInventoryRequest request) {
        return ResponseEntity.ok(inventoryService.update(productId, request));
    }
}