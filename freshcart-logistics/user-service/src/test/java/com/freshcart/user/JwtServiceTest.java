package com.freshcart.user;

import com.freshcart.user.security.JwtService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Unit test: no Spring context needed. */
class JwtServiceTest {

    private static final String SECRET = "unit-test-secret-key-that-is-at-least-32-bytes-long-123";

    @Test
    void generatedTokenContainsClaims() {
        JwtService jwt = new JwtService(SECRET, 60_000);
        String token = jwt.generateToken(7L, "a@freshcart.com", "CUSTOMER");

        Claims claims = jwt.parse(token);
        assertEquals("a@freshcart.com", claims.getSubject());
        assertEquals(7L, ((Number) claims.get("userId")).longValue());
        assertEquals("CUSTOMER", claims.get("role"));
    }

    @Test
    void tokenSignedWithAnotherSecretIsRejected() {
        JwtService issuer = new JwtService("another-secret-key-that-is-also-32-bytes-long-9876", 60_000);
        JwtService verifier = new JwtService(SECRET, 60_000);
        String forged = issuer.generateToken(1L, "x@freshcart.com", "ADMIN");

        assertThrows(JwtException.class, () -> verifier.parse(forged));
    }

    @Test
    void expiredTokenIsRejected() {
        JwtService jwt = new JwtService(SECRET, -1_000);
        String expired = jwt.generateToken(1L, "x@freshcart.com", "CUSTOMER");

        assertThrows(JwtException.class, () -> jwt.parse(expired));
    }
}
