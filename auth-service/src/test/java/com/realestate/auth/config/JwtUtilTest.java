package com.realestate.auth.config;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class JwtUtilTest {

    private static final String SECRET = "TestSecretKeyForRealEstateJwtValidationAtLeast64CharactersLongForHS512";
    private JwtUtil jwtUtil;

    @BeforeEach
    void setUp() {
        jwtUtil = new JwtUtil();
        ReflectionTestUtils.setField(jwtUtil, "secret", SECRET);
        ReflectionTestUtils.setField(jwtUtil, "expirationMs", 3600000L);
    }

    @Test
    void generateToken_containsUserIdRoleAndSubject() {
        String token = jwtUtil.generateToken(2L, "agent1@realestate.com", "AGENT");

        assertNotNull(token);
        Claims claims = Jwts.parser()
                .verifyWith(Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8)))
                .build()
                .parseSignedClaims(token)
                .getPayload();

        assertEquals("agent1@realestate.com", claims.getSubject());
        assertEquals(2L, claims.get("userId", Number.class).longValue());
        assertEquals("AGENT", claims.get("role", String.class));
        assertTrue(claims.getExpiration().getTime() > claims.getIssuedAt().getTime());
    }
}
