package com.freshcart.inventory.security;

/** The authenticated caller, built from the JWT claims. */
public record AuthUser(Long userId, String email, String role) {
}
