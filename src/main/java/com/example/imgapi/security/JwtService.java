package com.example.imgapi.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.security.Key;
import java.time.Instant;
import java.util.Date;

/**
 * Small JWT utility responsible for issuing and validating tokens.
 *
 * <p>For brevity, this uses a symmetric HS256 secret. In production, consider key rotation
 * and stronger secrets, or asymmetric keys, depending on your threat model.
 */
@Service
public class JwtService {

    /** Base secret (can be overridden via env var JWT_SECRET). */
    @Value("${jwt.secret:DEV_DEV_DEV_DEV_DEV_DEV_DEV_DEV_DEV_DEV_DEV_DEV_DEV_DEV_DEV_DEV}")
    private String secret;

    /** Token time-to-live in seconds. */
    @Value("${jwt.ttlSeconds:3600}")
    private long ttlSeconds;

    /** Build the JJWT signing key from the configured secret. */
    private Key key() {
        byte[] keyBytes = Decoders.BASE64.decode(java.util.Base64.getEncoder().encodeToString(secret.getBytes()));
        return Keys.hmacShaKeyFor(keyBytes);
    }

    /**
     * Issue a new JWT for the given principal.
     * @param username principal name
     * @return signed JWT string
     */
    public String generateToken(String username) {
        Instant now = Instant.now();
        return Jwts.builder()
                .setSubject(username)
                .setIssuedAt(Date.from(now))
                .setExpiration(Date.from(now.plusSeconds(ttlSeconds)))
                .signWith(key(), SignatureAlgorithm.HS256)
                .compact();
    }

    /**
     * Parse and validate a JWT, returning the principal name.
     * @param token bearer token
     * @return username (subject) if valid
     */
    public String parseUsername(String token) {
        return Jwts.parserBuilder().setSigningKey(key()).build()
                .parseClaimsJws(token).getBody().getSubject();
    }
}
