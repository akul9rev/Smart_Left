package com.smartleft.api.security;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.JWTVerificationException;
import com.auth0.jwt.interfaces.DecodedJWT;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;

@Component
public class JwtUtil {
    @Value("${jwt.secret:}")
    private String secret;

    @Value("${jwt.expiration:86400000}")
    private Long expiration;

    private Algorithm algorithm() {
        // Match the previous issuer's key-length selection, never the token header.
        byte[] key = secret.getBytes(StandardCharsets.UTF_8);
        if (key.length >= 64) return Algorithm.HMAC512(key);
        if (key.length >= 48) return Algorithm.HMAC384(key);
        if (key.length >= 32) return Algorithm.HMAC256(key);
        throw new IllegalStateException("JWT secret must contain at least 32 bytes");
    }

    private DecodedJWT verified(String token) {
        DecodedJWT claims = JWT.require(algorithm()).withClaimPresence("exp").build().verify(token);
        if (!claims.getHeaderClaim("zip").isMissing() || !claims.getHeaderClaim("enc").isMissing()
                || !claims.getHeaderClaim("crit").isMissing() || claims.getExpiresAt() == null
                || claims.getSubject() == null || claims.getSubject().isBlank()) {
            throw new JWTVerificationException("Unsupported token format or missing claims");
        }
        return claims;
    }

    public String extractUsername(String token) {
        return verified(token).getSubject();
    }

    public Date extractExpiration(String token) {
        return verified(token).getExpiresAt();
    }

    public String generateToken(UserDetails userDetails) {
        Instant now = Instant.now();
        return JWT.create().withSubject(userDetails.getUsername()).withIssuedAt(now)
                .withExpiresAt(now.plusMillis(expiration)).sign(algorithm());
    }

    public Boolean validateToken(String token, UserDetails userDetails) {
        try {
            return extractUsername(token).equals(userDetails.getUsername());
        } catch (JWTVerificationException invalid) {
            return false;
        }
    }
}
