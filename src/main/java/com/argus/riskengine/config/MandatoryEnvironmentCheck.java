package com.argus.riskengine.config;

import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;


@Component
public class MandatoryEnvironmentCheck {
    private final long tokenExpiry;
    private final long expirationSeconds;
    private final String issuer;
    private final String defaultSourceSystem;
    private final String defaultCurrency;
    private final BigDecimal minAmount;
    private final BigDecimal maxAmount;
    private final BigDecimal highAmountThreshold;
    private final long argusNormalMinIntervalMs;
    private final long argusNormalMaxIntervalMs;

    public MandatoryEnvironmentCheck(@Value("${REFRESH_TOKEN_EXPIRY}") long tokenExpiry, @Value("${ACCESS_TOKEN_EXPIRY}") long expirationSeconds, @Value("${ARGUS_ISSUER_KEY}") String issuer, @Value("${SIMULATOR_DEFAULT_SOURCE_SYSTEM}") String defaultSourceSystem, @Value("${SIMULATOR_DEFAULT_CURRENCY}") String defaultCurrency, @Value("${SIMULATOR_MIN_AMOUNT}") BigDecimal minAmount, @Value("${SIMULATOR_MAX_AMOUNT}") BigDecimal maxAmount, @Value("${SIMULATOR_HIGH_AMOUNT_THRESHOLD}") BigDecimal highAmountThreshold, @Value("${ARGUS_SIMULATOR_NORMAL_MIN_INTERVAL_MS}") long argusNormalMinIntervalMs, @Value("${ARGUS_SIMULATOR_NORMAL_MAX_INTERVAL_MS}") long argusNormalMaxIntervalMs) {
        this.tokenExpiry = tokenExpiry;
        this.expirationSeconds = expirationSeconds;
        this.issuer = issuer;
        this.defaultSourceSystem = defaultSourceSystem;
        this.defaultCurrency = defaultCurrency;
        this.minAmount = minAmount;
        this.maxAmount = maxAmount;
        this.highAmountThreshold = highAmountThreshold;
        this.argusNormalMinIntervalMs = argusNormalMinIntervalMs;
        this.argusNormalMaxIntervalMs = argusNormalMaxIntervalMs;
    }

    @PostConstruct
    public void checkIfAvailable() {
        if (tokenExpiry <= 0 || expirationSeconds <= 0 || !StringUtils.hasText(issuer) || !StringUtils.hasText(defaultSourceSystem) || !StringUtils.hasText(defaultCurrency) || !defaultCurrency.trim()
                                                                                                                                                                                                .matches("^[A-Za-z]{3}$") || minAmount.signum() <= 0 || maxAmount.signum() <= 0 || maxAmount.compareTo(minAmount) < 0 || minAmount.scale() > 2 || maxAmount.scale() > 2 || highAmountThreshold.signum() <= 0 || highAmountThreshold.compareTo(maxAmount) > 0 || highAmountThreshold.scale() > 2 || argusNormalMinIntervalMs <= 0 || argusNormalMaxIntervalMs <= 0 || argusNormalMinIntervalMs > argusNormalMaxIntervalMs) {
            throw new IllegalStateException("FATAL: Invalid Environment Configuration. Please Check And Restart");
        }
    }
}
