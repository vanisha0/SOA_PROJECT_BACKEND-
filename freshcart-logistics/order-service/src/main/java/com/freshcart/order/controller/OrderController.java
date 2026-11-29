package com.freshcart.order.controller;

import com.freshcart.order.dto.PlaceOrderRequest;
import com.freshcart.order.dto.StatusUpdateRequest;
import com.freshcart.order.model.Order;
import com.freshcart.order.security.AuthUser;
import com.freshcart.order.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService service;

    public OrderController(OrderService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<Order> place(@AuthenticationPrincipal AuthUser user,
                                       @Valid @RequestBody PlaceOrderRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.placeOrder(user, request));
    }

    @GetMapping
    public List<Order> mine(@AuthenticationPrincipal AuthUser user) {
        return service.myOrders(user);
    }

    @GetMapping("/all")
    @PreAuthorize("hasRole('ADMIN')")
    public List<Order> all() {
        return service.allOrders();
    }

    @GetMapping("/{id}")
    public Order get(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
        return service.getOrder(user, id);
    }

    @PostMapping("/{id}/cancel")
    public Order cancel(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
        return service.cancel(user, id);
    }

    @PutMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public Order updateStatus(@PathVariable Long id, @Valid @RequestBody StatusUpdateRequest request) {
        return service.updateStatus(id, request.status());
    }
}
