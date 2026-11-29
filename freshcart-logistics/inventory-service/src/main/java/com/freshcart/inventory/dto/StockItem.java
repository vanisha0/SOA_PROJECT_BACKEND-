package com.freshcart.inventory.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record StockItem(@NotNull Long productId, @Min(1) int quantity) {
}
