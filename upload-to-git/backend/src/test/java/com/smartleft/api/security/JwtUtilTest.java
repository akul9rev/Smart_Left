package com.smartleft.api.security;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.JWTVerificationException;
import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.User;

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
    void rejectsCompressedAndEncryptedFormats() {
        var signed = JWT.create().withSubject("test").withExpiresAt(Instant.now().plusSeconds(60))
                .withHeader(Map.of("zip", "DEF")).sign(Algorithm.HMAC256(secret));
        assertThrows(JWTVerificationException.class, () -> jwt.extractUsername(signed));
        assertThrows(JWTVerificationException.class, () -> jwt.extractUsername("a.b.c.d.e"));
    }

    @Test
    void requiresValidSignatureAndExpiration() {
        var key = Algorithm.HMAC256(secret);
        var missing = JWT.create().withSubject("test").sign(key);
        var expired = JWT.create().withSubject("test").withExpiresAt(Instant.now().minusSeconds(60)).sign(key);
        var wrong = JWT.create().withSubject("test").withExpiresAt(Instant.now().plusSeconds(60))
                .sign(Algorithm.HMAC256(UUID.randomUUID().toString()));
        for (String token : new String[]{missing, expired, wrong}) {
            assertThrows(JWTVerificationException.class, () -> jwt.extractUsername(token));
        }
    }
}
