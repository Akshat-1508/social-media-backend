package com.socialapp.api_gateway.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;

class JwtUtilTest {

    private static final String SECRET = "test-secret-key-that-is-at-least-32-bytes-long!!";

    private JwtUtil jwtUtil;
    private SecretKey signingKey;

    @BeforeEach
    void setUp() {
        jwtUtil = new JwtUtil();
        ReflectionTestUtils.setField(jwtUtil, "secret", SECRET);
        signingKey = Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void validateAndExtractClaims_validToken_returnsExpectedClaims() {
        String token = Jwts.builder()
                .subject("alice@example.com")
                .claim("userId", 42L)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 60_000))
                .signWith(signingKey)
                .compact();

        Claims claims = jwtUtil.validateAndExtractClaims(token);

        assertEquals("alice@example.com", claims.getSubject());
        assertEquals(42L, claims.get("userId", Long.class));
        assertTrue(jwtUtil.isValid(token));
    }

    @Test
    void isValid_expiredToken_returnsFalse() {
        String token = Jwts.builder()
                .subject("alice@example.com")
                .claim("userId", 42L)
                .issuedAt(new Date(System.currentTimeMillis() - 120_000))
                .expiration(new Date(System.currentTimeMillis() - 60_000))
                .signWith(signingKey)
                .compact();

        assertFalse(jwtUtil.isValid(token));
    }

    @Test
    void isValid_tamperedOrMalformedToken_returnsFalse() {
        assertFalse(jwtUtil.isValid("not.a.jwt"));
        assertFalse(jwtUtil.isValid(""));
    }

    @Test
    void isValid_signedWithDifferentSecret_returnsFalse() {
        SecretKey otherKey = Keys.hmacShaKeyFor("another-secret-key-that-is-32-bytes-or-more!!".getBytes(StandardCharsets.UTF_8));
        String token = Jwts.builder()
                .subject("alice@example.com")
                .claim("userId", 42L)
                .expiration(new Date(System.currentTimeMillis() + 60_000))
                .signWith(otherKey)
                .compact();

        assertFalse(jwtUtil.isValid(token));
    }
}
