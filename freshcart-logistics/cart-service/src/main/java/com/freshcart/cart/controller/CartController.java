package com.freshcart.cart.controller;

import com.freshcart.cart.dto.AddItemRequest;
import com.freshcart.cart.dto.CartView;
import com.freshcart.cart.dto.UpdateQuantityRequest;
import com.freshcart.cart.service.CartService;
import com.freshcart.cart.security.AuthUser;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/cart")
public class CartController {

    private final CartService service;

    public CartController(CartService service) {
        this.service = service;
    }

    @GetMapping
    public CartView view(@AuthenticationPrincipal AuthUser user) {
        return service.view(user.userId());
    }

    @PostMapping("/items")
    public CartView add(@AuthenticationPrincipal AuthUser user, @Valid @RequestBody AddItemRequest request) {
        return service.addItem(user.userId(), request);
    }

    @PutMapping("/items/{productId}")
    public CartView update(@AuthenticationPrincipal AuthUser user, @PathVariable Long productId,
                           @Valid @RequestBody UpdateQuantityRequest request) {
        return service.updateQuantity(user.userId(), productId, request.quantity());
    }

    @DeleteMapping("/items/{productId}")
    public CartView remove(@AuthenticationPrincipal AuthUser user, @PathVariable Long productId) {
        return service.removeItem(user.userId(), productId);
    }

    @DeleteMapping
    public ResponseEntity<Void> clear(@AuthenticationPrincipal AuthUser user) {
        service.clear(user.userId());
        return ResponseEntity.noContent().build();
    }
}
