package com.freshcart.inventory.controller;

import com.freshcart.inventory.dto.StockUpsertRequest;
import com.freshcart.inventory.model.Inventory;
import com.freshcart.inventory.service.InventoryService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Public (through the gateway) inventory API. */
@RestController
@RequestMapping("/api/inventory")
public class InventoryController {

    private final InventoryService service;

    public InventoryController(InventoryService service) {
        this.service = service;
    }

    @GetMapping("/{productId}")
    public Inventory get(@PathVariable Long productId,
                         @RequestParam(defaultValue = InventoryService.DEFAULT_STORE) String storeCode) {
        return service.get(productId, storeCode);
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public List<Inventory> all() {
        return service.all();
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public Inventory upsert(@Valid @RequestBody StockUpsertRequest request) {
        return service.upsert(request);
    }

    @PutMapping("/{productId}/restock")
    @PreAuthorize("hasRole('ADMIN')")
    public Inventory restock(@PathVariable Long productId,
                             @RequestParam(defaultValue = InventoryService.DEFAULT_STORE) String storeCode,
                             @RequestParam int quantity) {
        return service.restock(productId, storeCode, quantity);
    }

    @GetMapping("/low-stock")
    @PreAuthorize("hasRole('ADMIN')")
    public List<Inventory> lowStock() {
        return service.lowStock();
    }

    @GetMapping("/expiring")
    @PreAuthorize("hasRole('ADMIN')")
    public List<Inventory> expiring(@RequestParam(defaultValue = "2") int days) {
        return service.expiringWithin(days);
    }
}
