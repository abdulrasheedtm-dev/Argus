package com.argus.riskengine.config;

import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
public class MandatoryEnvironmentCheck {
    private final long tokenExpiry;
    private final long expirationSeconds;
    private final String issuer;

    public MandatoryEnvironmentCheck(@Value("${REFRESH_TOKEN_EXPIRY}") long tokenExpiry, @Value("${ACCESS_TOKEN_EXPIRY}") long expirationSeconds, @Value("${ARGUS_ISSUER_KEY}") String issuer) {
        this.tokenExpiry = tokenExpiry;
        this.expirationSeconds = expirationSeconds;
        this.issuer = issuer;
    }

    @PostConstruct
    public void checkIfAvailable() {
        if (tokenExpiry <= 0 || expirationSeconds <= 0 || !StringUtils.hasText(issuer)) {
            throw new IllegalStateException("FATAL: Invalid Environment Configuration. Please Check And Restart");
        }
    }
}
