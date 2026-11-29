package com.freshcart.order.dto;

import jakarta.validation.constraints.NotBlank;

/** storeCode is optional; defaults to DS-001. */
public record PlaceOrderRequest(String storeCode, @NotBlank String deliveryAddress) {
}
