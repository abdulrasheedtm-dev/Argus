package com.argus.riskengine.security;

import com.argus.riskengine.common.enums.UserRole;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import javax.crypto.SecretKey;
import java.util.Collections;
import java.util.Date;
import java.util.List;

@Service
public class JwtTokenAuthenticator {
    private final SecretKey secretKey;
    private final String issuer;

    public JwtTokenAuthenticator(SecretKey secretKey, @Value("${ARGUS_ISSUER_KEY}") String issuer) {
        this.issuer = issuer;
        this.secretKey = secretKey;
    }

    public Authentication authenticate(String token) {
        if (token == null || !StringUtils.hasText(token)) {
            throw new IllegalArgumentException("Invalid token");
        }
        Claims claim = Jwts.parser()
                           .verifyWith(secretKey)
                           .requireIssuer(issuer)
                           .build()
                           .parseSignedClaims(token)
                           .getPayload();
        Integer userId = Integer.valueOf(claim.getSubject());
        String role = claim.get("role", String.class);
        Date expiry = claim.getExpiration();
        if (expiry == null) {
            throw new IllegalArgumentException("Invalid Credentials");
        }
        if (userId <= 0) {
            throw new IllegalArgumentException("Invalid Credentials");
        }
        if (!StringUtils.hasText(role)) {
            throw new IllegalArgumentException("Invalid Role");
        }
        UserRole derivedRole = UserRole.valueOf(role);
        List<GrantedAuthority> authorities = Collections.singletonList(new SimpleGrantedAuthority("ROLE_" + derivedRole.name()));
        return new UsernamePasswordAuthenticationToken(userId, null, authorities);
    }
}
