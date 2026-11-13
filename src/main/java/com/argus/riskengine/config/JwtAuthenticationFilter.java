package com.argus.riskengine.config;

import com.argus.riskengine.common.enums.UserRole;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.crypto.SecretKey;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Date;
import java.util.List;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    private final SecretKey secretKey;
    private final String issuer;

    public JwtAuthenticationFilter(SecretKey secretKey, @Value("${ARGUS_ISSUER_KEY}") String issuer) {
        this.issuer = issuer;
        this.secretKey = secretKey;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {

        try {
            final String authHeader = request.getHeader("Authorization");
            if (authHeader == null) {
                filterChain.doFilter(request, response);
                return;
            }
            if (!authHeader.startsWith("Bearer ")) {
                filterChain.doFilter(request, response);
                return;
            }
            final String token = authHeader.substring(7);
            Claims claim = Jwts.parser()
                               .verifyWith(secretKey)
                               .requireIssuer(issuer)
                               .build()
                               .parseSignedClaims(token)
                               .getPayload();
            String userId = claim.getSubject();
            String role = claim.get("role", String.class);
            Date expiry = claim.getExpiration();
            if (expiry == null) {
                throw new IllegalArgumentException("Invalid Credentials");
            }
            if (!StringUtils.hasText(userId)) {
                throw new IllegalArgumentException("Invalid Credentials");
            }
            if (!StringUtils.hasText(role)) {
                throw new IllegalArgumentException("Invalid Role");
            }
            UserRole derivedRole = UserRole.valueOf(role);
            List<GrantedAuthority> authorities = Collections.singletonList(new SimpleGrantedAuthority("ROLE_" + derivedRole.name()));
            if (SecurityContextHolder.getContext()
                                     .getAuthentication() == null) {
                UsernamePasswordAuthenticationToken newToken = new UsernamePasswordAuthenticationToken(userId, null, authorities);
                newToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                SecurityContextHolder.getContext()
                                     .setAuthentication(newToken);
            }
        } catch (JwtException | IllegalArgumentException ex) {
            SecurityContextHolder.clearContext();
        }
        filterChain.doFilter(request, response);
    }
}
