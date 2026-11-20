package com.argus.riskengine.config;

import com.argus.riskengine.security.JwtTokenAuthenticator;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;


@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    private final JwtTokenAuthenticator tokenAuthenticator;
    private final ArgusAuthenticationEntryPoint entryPoint;

    public JwtAuthenticationFilter(JwtTokenAuthenticator tokenAuthenticator, ArgusAuthenticationEntryPoint entryPoint) {
        this.tokenAuthenticator = tokenAuthenticator;
        this.entryPoint = entryPoint;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {

        final String authHeader = request.getHeader("Authorization");
        if (authHeader == null || !StringUtils.hasText(authHeader)) {
            filterChain.doFilter(request, response);
            return;
        }
        if (!authHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }
        try {
            final String token = authHeader.substring(7);
            if (!StringUtils.hasText(token)) {
                throw new IllegalArgumentException("Invalid token");
            }
            Authentication authenticatedToken = tokenAuthenticator.authenticate(token);
            if (SecurityContextHolder.getContext()
                                     .getAuthentication() == null) {
                SecurityContextHolder.getContext()
                                     .setAuthentication(authenticatedToken);
            }
        } catch (JwtException | IllegalArgumentException ex) {
            SecurityContextHolder.clearContext();
            entryPoint.commence(request, response, new BadCredentialsException("Invalid token", ex));
            return;
        }
        filterChain.doFilter(request, response);
    }
}
