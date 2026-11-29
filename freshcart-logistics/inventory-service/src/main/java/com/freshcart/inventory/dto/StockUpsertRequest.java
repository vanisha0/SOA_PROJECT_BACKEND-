package com.freshcart.inventory.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record StockUpsertRequest(
        @NotNull Long productId,
        String storeCode,
        @Min(0) int quantity,
        @Min(0) int reorderLevel,
        LocalDate expiryDate) {
}
