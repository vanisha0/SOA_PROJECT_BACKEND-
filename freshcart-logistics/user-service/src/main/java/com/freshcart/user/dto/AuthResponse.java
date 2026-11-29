package com.freshcart.user.dto;

public record AuthResponse(String token, String tokenType, long expiresInMs, Long userId, String email, String role) {
}
