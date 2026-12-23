package com.ritik.ticket_booking.security;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Date;

import javax.crypto.SecretKey;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.ritik.ticket_booking.model.User;

import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

@Service
public class JwtService {

    private static final Logger log = LoggerFactory.getLogger(JwtService.class);

    private final SecretKey key;
    private final Duration expiry;

    public JwtService(@Value("${jwt.secret:}") String secret,
                      @Value("${jwt.expiry-minutes:60}") long expiryMinutes) {
        if (secret == null || secret.isBlank()) {
            // No JWT_SECRET set: use a random key. Fine for development, but every
            // restart logs everyone out. Set JWT_SECRET (32+ characters) to keep logins.
            log.warn("JWT_SECRET is not set. Using a random key: users are logged out on every restart.");
            this.key = Jwts.SIG.HS256.key().build();
        } else {
            byte[] bytes = secret.getBytes(StandardCharsets.UTF_8);
            if (bytes.length < 32) {
                throw new IllegalStateException("JWT_SECRET must be at least 32 characters long.");
            }
            this.key = Keys.hmacShaKeyFor(bytes);
        }
        this.expiry = Duration.ofMinutes(expiryMinutes);
    }

    public String createToken(User user) {
        Date now = new Date();
        return Jwts.builder()
                .subject(String.valueOf(user.getId()))
                .claim("email", user.getEmail())
                .issuedAt(now)
                .expiration(new Date(now.getTime() + expiry.toMillis()))
                .signWith(key)
                .compact();
    }

    /** Returns the user id inside a valid token, or null if the token is invalid or expired. */
    public Long readUserId(String token) {
        try {
            String subject = Jwts.parser().verifyWith(key).build()
                    .parseSignedClaims(token)
                    .getPayload()
                    .getSubject();
            return Long.valueOf(subject);
        } catch (JwtException | IllegalArgumentException e) {
            return null;
        }
    }
}
