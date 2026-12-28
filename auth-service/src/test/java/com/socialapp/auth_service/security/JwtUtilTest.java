package com.socialapp.auth_service.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;

class JwtUtilTest {

    private JwtUtil jwtUtil;

    @BeforeEach
    void setUp() {
        jwtUtil = new JwtUtil();
        ReflectionTestUtils.setField(jwtUtil, "secret", "test-secret-key-that-is-at-least-32-bytes-long!!");
        ReflectionTestUtils.setField(jwtUtil, "accessTokenExpirationMs", 60_000L);
    }

    @Test
    void generateAccessToken_embedsUserIdAndEmail() {
        String token = jwtUtil.generateAccessToken(7L, "bob@example.com");

        assertTrue(jwtUtil.isTokenValid(token));
        assertEquals(7L, jwtUtil.extractUserId(token));
        assertEquals("bob@example.com", jwtUtil.extractEmail(token));
    }

    @Test
    void isTokenValid_expiredToken_returnsFalse() {
        ReflectionTestUtils.setField(jwtUtil, "accessTokenExpirationMs", -10_000L);
        String expired = jwtUtil.generateAccessToken(7L, "bob@example.com");

        assertFalse(jwtUtil.isTokenValid(expired));
    }
}
