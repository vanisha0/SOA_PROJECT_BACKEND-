package com.freshcart.order.dto;

public record NotificationRequest(Long userId, Long orderId, String type, String message) {
}
