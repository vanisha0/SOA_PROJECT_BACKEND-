package com.freshcart.inventory.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record StockRequest(@NotBlank String storeCode, @NotEmpty @Valid List<StockItem> items) {
}
