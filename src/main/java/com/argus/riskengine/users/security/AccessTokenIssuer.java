package com.argus.riskengine.users.security;

import com.argus.riskengine.common.enums.UserRole;
import io.jsonwebtoken.Jwts;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.util.Date;

@Service
public class AccessTokenIssuer {
    private final String issuer;
    private final long expirationSeconds;
    private final SecretKey secretKey;

    public AccessTokenIssuer(SecretKey secretKey, @Value("${ARGUS_ISSUER_KEY}") String issuer, @Value("${ACCESS_TOKEN_EXPIRY}") long expirationSeconds) {
        this.issuer = issuer;
        this.expirationSeconds = expirationSeconds;
        this.secretKey = secretKey;
    }

    public String generateToken(Integer userId, UserRole role) {
        if (userId == null || role == null || expirationSeconds <= 0) {
            throw new IllegalStateException("Check the credentials passed");
        }
        Instant now = Instant.now();
        Instant expireAt = now.plusSeconds(expirationSeconds);
        return Jwts.builder()
                   .subject(String.valueOf(userId))
                   .issuer(issuer)
                   .issuedAt(Date.from(now))
                   .expiration(Date.from(expireAt))
                   .claim("role", role.name())
                   .signWith(secretKey, Jwts.SIG.HS256)
                   .compact();
    }
}
