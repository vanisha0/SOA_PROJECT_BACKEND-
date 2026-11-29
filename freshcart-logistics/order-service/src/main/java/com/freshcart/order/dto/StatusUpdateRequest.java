package com.freshcart.order.dto;

import com.freshcart.order.model.OrderStatus;
import jakarta.validation.constraints.NotNull;

public record StatusUpdateRequest(@NotNull OrderStatus status) {
}
