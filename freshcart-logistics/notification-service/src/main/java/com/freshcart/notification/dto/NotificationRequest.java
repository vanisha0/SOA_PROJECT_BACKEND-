package com.freshcart.notification.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record NotificationRequest(@NotNull Long userId, Long orderId, @NotBlank String type, @NotBlank String message) {
}
