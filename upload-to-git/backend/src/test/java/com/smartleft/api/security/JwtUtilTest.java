package com.smartleft.api.security;

import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.User;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class JwtUtilTest {
    private final JwtUtil jwt = new JwtUtil();
    private final String secret = UUID.randomUUID().toString();

    @BeforeEach
    void configure() throws ReflectiveOperationException {
        var key = JwtUtil.class.getDeclaredField("secret");
        key.setAccessible(true);
        key.set(jwt, secret);
        var expiry = JwtUtil.class.getDeclaredField("expiration");
        expiry.setAccessible(true);
        expiry.set(jwt, 60000L);
    }

    @Test
    void ordinaryTokensStillValidate() {
        var user = User.withUsername("test").password("unused").roles("USER").build();
        var token = jwt.generateToken(user);
        assertEquals("test", jwt.extractUsername(token));
        assertTrue(jwt.validateToken(token, user));
    }

    @Test
    void rejectsCompressedClaims() {
        var key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        var token = Jwts.builder().subject("test").compressWith(Jwts.ZIP.DEF).signWith(key).compact();
        assertThrows(JwtException.class, () -> jwt.extractUsername(token));
    }

    @Test
    void rejectsEncryptedClaims() {
        var key = Jwts.ENC.A256GCM.key().build();
        var token = Jwts.builder().subject("test").encryptWith(key, Jwts.ENC.A256GCM).compact();
        assertThrows(JwtException.class, () -> jwt.extractUsername(token));
    }
}
