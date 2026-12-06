package com.vetsm.backend.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertEquals;

class JwtUtilTest {

    private static final String SECRET = "test-secret-with-more-than-32-bytes-long";

    @Test
    void generaValidaYExtraeLosDatosDelToken() {
        JwtUtil jwtUtil = new JwtUtil(SECRET, 60_000);
        String token = jwtUtil.generateToken("tutor@example.com", "ROLE_USER");

        assertTrue(jwtUtil.validateToken(token));
        assertEquals("tutor@example.com", jwtUtil.extractUsername(token));
        assertEquals("ROLE_USER", jwtUtil.extractRole(token));
    }

    @Test
    void rechazaUnSecretoDemasiadoCorto() {
        assertThrows(IllegalArgumentException.class, () -> new JwtUtil("short-secret", 60_000));
    }

    @Test
    void tokenInvalidoYTokenExpiradoNoSonValidos() {
        JwtUtil jwtUtil = new JwtUtil(SECRET, 60_000);
        String expiredToken = new JwtUtil(SECRET, -1).generateToken("tutor@example.com", "ROLE_USER");

        assertFalse(jwtUtil.validateToken("not-a-jwt"));
        assertFalse(jwtUtil.validateToken(expiredToken));
    }
}
