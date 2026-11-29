package com.freshcart.inventory.controller;

import com.freshcart.inventory.dto.StockRequest;
import com.freshcart.inventory.service.InventoryService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Service-to-service endpoints used by order-service.
 * The API Gateway has NO route for /internal/**, so clients cannot reach these from outside.
 */
@RestController
@RequestMapping("/internal/inventory")
public class InternalInventoryController {

    private final InventoryService service;

    public InternalInventoryController(InventoryService service) {
        this.service = service;
    }

    @PostMapping("/reserve")
    public ResponseEntity<Void> reserve(@Valid @RequestBody StockRequest request) {
        service.reserve(request);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/release")
    public ResponseEntity<Void> release(@Valid @RequestBody StockRequest request) {
        service.release(request);
        return ResponseEntity.ok().build();
    }
}
