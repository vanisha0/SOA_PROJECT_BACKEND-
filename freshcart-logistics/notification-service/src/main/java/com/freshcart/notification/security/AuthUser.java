package com.freshcart.notification.security;

/** The authenticated caller, built from the JWT claims. */
public record AuthUser(Long userId, String email, String role) {
}
