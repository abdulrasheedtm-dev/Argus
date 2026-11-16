package com.argus.riskengine.simulator.service;

import com.argus.riskengine.simulator.model.AccountProfile;
import com.argus.riskengine.simulator.model.TransactionChannel;
import com.argus.riskengine.simulator.model.TransactionEvent;
import com.argus.riskengine.simulator.model.TransactionEventRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
public class TransactionEventGenerator {

    private static final Pattern IP4_REGEX = Pattern.compile("^(25[0-5]|2[0-4][0-9]|1[0-9]{2}|[1-9]?[0-9])(\\.(25[0-5]|2[0-4][0-9]|1[0-9]{2}|[1-9]?[0-9])){3}$");
    private final String defaultSourceSystem;
    private final String defaultCurrency;
    private final AccountProfileRegistry registry;

    public TransactionEventGenerator(@Value("${SIMULATOR_DEFAULT_SOURCE_SYSTEM}") String defaultSourceSystem, @Value("${SIMULATOR_DEFAULT_CURRENCY}") String defaultCurrency, AccountProfileRegistry registry) {
        this.defaultSourceSystem = (defaultSourceSystem != null && StringUtils.hasText(defaultSourceSystem)) ? defaultSourceSystem.trim() : defaultSourceSystem;
        this.defaultCurrency = (defaultCurrency != null && StringUtils.hasText(defaultCurrency)) ? defaultCurrency.trim()
                                                                                                                  .toUpperCase(Locale.ROOT) : defaultCurrency;
        this.registry = registry;
    }

    public TransactionEvent generateEvent(TransactionEventRequest request) {
        if (request == null || request.accountId() == null || request.accountId() <= 0 || request.recipientId() == null || request.recipientId() <= 0 || request.amount() == null || request.amount()
                                                                                                                                                                                            .signum() <= 0) {
            throw new IllegalArgumentException("Invalid request");
        }
        if (request.transactionId() != null && !StringUtils.hasText(request.transactionId())) {
            throw new IllegalArgumentException("Invalid request");
        }
        if (request.sourceSystem() != null && !StringUtils.hasText(request.sourceSystem())) {
            throw new IllegalArgumentException("Invalid request");
        }
        if (request.channel() != null && !StringUtils.hasText(request.channel())) {
            throw new IllegalArgumentException("Invalid request");
        }
        if (request.currency() != null && !StringUtils.hasText(request.currency())) {
            throw new IllegalArgumentException("Invalid request");
        }
        if (request.currency() != null && !request.currency()
                                                  .trim()
                                                  .matches("^[A-Za-z]{3}$")) {
            throw new IllegalArgumentException("Invalid request");
        }
        if (request.deviceId() != null && request.deviceId() <= 0) {
            throw new IllegalArgumentException("Invalid request");
        }
        if (request.ipAddress() != null && !StringUtils.hasText(request.ipAddress())) {
            throw new IllegalArgumentException("Invalid request");
        }
        if (request.ipAddress() != null && !IP4_REGEX.matcher(request.ipAddress()
                                                                     .trim())
                                                     .matches()) {
            throw new IllegalArgumentException("Invalid request");
        }
        TransactionChannel derivedChannel = null;
        if (request.channel() != null) {
            derivedChannel = TransactionChannel.valueOf(request.channel()
                                                               .trim()
                                                               .toUpperCase(Locale.ROOT));
        }
        String randomTransactionId = request.transactionId();
        String sourceSystem = request.sourceSystem();
        Instant timestamp = request.timestamp();
        String currency = request.currency();
        Integer deviceId = request.deviceId();
        String ipAddress = request.ipAddress();
        AccountProfile profile = null;
        if (request.transactionId() == null) {
            randomTransactionId = String.valueOf(UUID.randomUUID());
        }
        if (request.sourceSystem() == null) {
            sourceSystem = defaultSourceSystem;
        }
        if (request.timestamp() == null) {
            timestamp = Instant.now();
        }
        if (request.currency() == null) {
            currency = defaultCurrency;
        }
        randomTransactionId = randomTransactionId.trim();
        sourceSystem = sourceSystem.trim();
        currency = currency.trim()
                           .toUpperCase(Locale.ROOT);
        if (request.ipAddress() != null) {
            ipAddress = ipAddress.trim();
        }
        if (request.deviceId() == null || request.ipAddress() == null) {
            profile = registry.getOrCreateProfile(request.accountId());
        }
        if (request.deviceId() == null) {
            deviceId = profile.normalDeviceId();
        }
        if (request.ipAddress() == null) {
            ipAddress = profile.normalIpAddress();
        }
        if (request.channel() == null) {
            derivedChannel = TransactionChannel.WEB;
        }
        return new TransactionEvent(randomTransactionId, sourceSystem, request.accountId(), request.recipientId(), request.amount(), currency, timestamp, deviceId, ipAddress, derivedChannel.name());
    }
}
