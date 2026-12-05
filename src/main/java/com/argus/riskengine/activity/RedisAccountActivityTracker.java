package com.argus.riskengine.activity;

import com.argus.riskengine.common.exception.DuplicateTransactionException;
import com.argus.riskengine.simulator.model.TransactionEvent;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;


import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Component
public class RedisAccountActivityTracker implements AccountActivityTracker {
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final DefaultRedisScript<List> recordActivityScript;

    public RedisAccountActivityTracker(StringRedisTemplate redisTemplate, ObjectMapper objectMapper) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
        this.recordActivityScript = new DefaultRedisScript<>();
        this.recordActivityScript.setLocation(new ClassPathResource("redis/record-activity.lua"));
        this.recordActivityScript.setResultType(List.class);
    }

    private void validateEvent(TransactionEvent event) {
        if (event == null) {
            throw new IllegalArgumentException("Transaction event cannot be null");
        }
        if (!StringUtils.hasText(event.transactionId())) {
            throw new IllegalArgumentException("Transaction ID is required");
        }
        if (event.accountId() == null || event.recipientId() == null) {
            throw new IllegalArgumentException("Account IDs are required");
        }
        if (event.accountId()
                 .equals(event.recipientId())) {
            throw new IllegalArgumentException("Sender and recipient cannot be same");
        }
        if (event.amount() == null || event.amount()
                                           .signum() <= 0) {
            throw new IllegalArgumentException("Transaction amount must be positive");
        }
        if (event.timestamp() == null) {
            throw new IllegalArgumentException("Transaction timestamp is required");
        }
        if (!"INR".equals(event.currency())) {
            throw new IllegalArgumentException("Only INR transaction are supported");
        }
    }

    private ActivityTransactionRecord createActivityRecord(TransactionEvent event) {
        return new ActivityTransactionRecord(event.transactionId(), event.accountId(), event.recipientId(), event.amount(), event.currency(), event.timestamp(), event.deviceId(), event.ipAddress());
    }

    private String serializeActivityRecord(ActivityTransactionRecord record) {
        try {
            return objectMapper.writeValueAsString(record);
        } catch (JacksonException ex) {
            throw new IllegalStateException("Unable to serialize activity transaction record", ex);
        }
    }

    private List<String> createRedisKeys(TransactionEvent event) {
        List<String> keys = new ArrayList<>();
        keys.add(ActivityScriptParameters.TRANSACTION_DETAILS_KEY, ActivityRedisKeys.transactionDetails(event.transactionId()));
        keys.add(ActivityScriptParameters.OUTGOING_KEY, ActivityRedisKeys.outgoing(event.accountId()));
        keys.add(ActivityScriptParameters.INCOMING_KEY, ActivityRedisKeys.incoming(event.recipientId()));
        keys.add(ActivityScriptParameters.RELATIONSHIP_KEY, ActivityRedisKeys.relationship(event.accountId(), event.recipientId()));
        return keys;
    }

    private List<String> createScriptArguments(TransactionEvent event, String transactionJson) {
        List<String> arguments = new ArrayList<>();
        arguments.add(ActivityScriptParameters.TRANSACTION_ID_ARG, event.transactionId());
        arguments.add(ActivityScriptParameters.TIMESTAMP_ARG, String.valueOf(event.timestamp()
                                                                                  .toEpochMilli()));
        arguments.add(ActivityScriptParameters.TRANSACTION_JSON_ARG, transactionJson);
        return arguments;

    }

    @Override
    public void record(TransactionEvent event) {
        validateEvent(event);
        ActivityTransactionRecord record = createActivityRecord(event);
        String transactionJson = serializeActivityRecord(record);
        List<String> keys = createRedisKeys(event);
        List<String> arguments = createScriptArguments(event, transactionJson);
        List<?> result;
        if (keys.size() != ActivityScriptParameters.KEY_COUNT) {
            throw new IllegalArgumentException("Invalid keys");
        }
        if (arguments.size() != ActivityScriptParameters.ARGUMENT_COUNT) {
            throw new IllegalArgumentException("Invalid arguments");
        }
        try {
            result = redisTemplate.execute(recordActivityScript, keys, arguments.toArray());
        } catch (DataAccessException ex) {
            throw new IllegalStateException("Redis activity recording failed", ex);
        }
        if (result == null || result.size() != 2) {
            throw new IllegalStateException("Unexpected redis script response");
        }
        Object statusValue = result.getFirst();
        String receivedMessage = (String) result.get(1);
        if (!(statusValue instanceof Number status) || !(receivedMessage instanceof String message)) {
            throw new IllegalStateException("Invalid redis script response");
        }
        switch (status.intValue()) {
            case 1 -> {
                if ("RECORDED".equals(message)) {
                    return;
                }
            }
            case 0 -> {
                if ("DUPLICATE".equals(message)) {
                    throw new DuplicateTransactionException("Duplicate transaction");
                }
            }
            case -1 -> {
                throw new IllegalArgumentException("Transaction rejected by tracker: " + message);
            }
        }
        throw new IllegalStateException("Unexpected redis script response");
    }

    private TransactionActivitySummary calculateSummary(List<ActivityTransactionRecord> records, boolean incoming) {
        long transactionCount = 0;
        BigDecimal totalAmount = BigDecimal.ZERO;
        Set<Integer> distinctCounterParties = new HashSet<>();
        for (ActivityTransactionRecord record : records) {
            transactionCount += 1;
            totalAmount = totalAmount.add(record.amount());
            distinctCounterParties.add(incoming ? record.accountId() : record.recipientId());
        }
        return new TransactionActivitySummary(transactionCount, totalAmount, distinctCounterParties.size());
    }

    private void validateActivityQuery(Integer accountId, Instant from, Instant to) {
        Instant now = Instant.now();
        Instant cutoff = now.minus(Duration.ofHours(24));
        if (accountId == null || from == null || to == null) {
            throw new IllegalArgumentException("Invalid account ID or time");
        }
        if (from.isAfter(to)) {
            throw new IllegalArgumentException("From cannot be after to");
        }
        if (to.isAfter(now)) {
            throw new IllegalArgumentException("To cannot be in the future");
        }
        if (!from.isAfter(cutoff)) {
            throw new IllegalArgumentException("From cannot be older than 24 hours");
        }
    }

    @Override
    public AccountActivitySnapshot getActivity(Integer accountId, Instant from, Instant to) {
        validateActivityQuery(accountId, from, to);
        long fromMs = from.toEpochMilli();
        long toMs = to.toEpochMilli();
        Set<String> outgoing;
        Set<String> incoming;
        String outgoingKey = ActivityRedisKeys.outgoing(accountId);
        String incomingKey = ActivityRedisKeys.incoming(accountId);
        try {
            outgoing = redisTemplate.opsForZSet()
                                    .rangeByScore(outgoingKey, fromMs, toMs);
            incoming = redisTemplate.opsForZSet()
                                    .rangeByScore(incomingKey, fromMs, toMs);
        } catch (DataAccessException ex) {
            throw new IllegalStateException("Unable to query redis", ex);
        }
        if (outgoing == null || incoming == null) {
            throw new IllegalStateException("Unexpected redis response");
        }
        List<ActivityTransactionRecord> outgoingRecords = retrieveRecord(outgoing);
        List<ActivityTransactionRecord> incomingRecords = retrieveRecord(incoming);
        TransactionActivitySummary outgoingSummary = calculateSummary(outgoingRecords, false);
        TransactionActivitySummary incomingSummary = calculateSummary(incomingRecords, true);
        return new AccountActivitySnapshot(outgoingSummary, incomingSummary);
    }

    private List<ActivityTransactionRecord> retrieveRecord(Set<String> ids) {
        if (ids == null) {
            throw new IllegalArgumentException("Invalid ids");
        }
        if (ids.isEmpty()) {
            return List.of();
        }
        List<String> keys = new ArrayList<>();
        List<String> transactionDetails;
        List<String> convertedIds = new ArrayList<>(ids);
        for (String key : convertedIds) {
            keys.add(ActivityRedisKeys.transactionDetails(key));
        }
        try {
            transactionDetails = redisTemplate.opsForValue()
                                              .multiGet(keys);
        } catch (DataAccessException ex) {
            throw new IllegalStateException("Unable to retrieve transaction details", ex);
        }
        if (transactionDetails == null) {
            throw new IllegalStateException("Unexpected response from redis");
        }
        if (transactionDetails.size() != convertedIds.size()) {
            throw new IllegalStateException("Unexpected number of transaction details");
        }
        List<ActivityTransactionRecord> records = new ArrayList<>();
        ActivityTransactionRecord record;
        String transactionRecord;
        for (int i = 0; i < transactionDetails.size(); i++) {
            try {
                transactionRecord = transactionDetails.get(i);
                if (!StringUtils.hasText(transactionRecord)) {
                    throw new IllegalStateException("Unable to process invalid details");
                }
                record = objectMapper.readValue(transactionRecord, ActivityTransactionRecord.class);
            } catch (JacksonException ex) {
                throw new IllegalStateException("Failed to deserialize", ex);
            }
            if (record == null) {
                throw new IllegalStateException("Unexpected result from deserialization");
            }
            if (!StringUtils.hasText(record.transactionId())) {
                throw new IllegalStateException("Transaction ID is required");
            }
            if (record.amount() == null || record.amount()
                                                 .signum() <= 0) {
                throw new IllegalStateException("Transaction amount must be positive");
            }
            if (record.accountId() == null || record.recipientId() == null) {
                throw new IllegalStateException("Account IDs are required");
            }
            if (record.accountId()
                      .equals(record.recipientId())) {
                throw new IllegalStateException("Sender and recipient cannot be same");
            }
            if (record.timestamp() == null) {
                throw new IllegalStateException("Transaction timestamp is required");
            }
            if (!"INR".equals(record.currency())) {
                throw new IllegalStateException("Only INR transaction are supported");
            }
            if (!record.transactionId()
                       .equals(convertedIds.get(i))) {
                throw new IllegalStateException("Transaction ID mismatch");
            }
            records.add(record);
        }
        return records;
    }


    @Override
    public AccountRelationshipSnapshot getRelationshipActivity(Integer senderId, Integer recipientId, Instant from, Instant to) {
        if (senderId == null || recipientId == null || senderId.equals(recipientId) || from == null || to == null) {
            throw new IllegalArgumentException("Invalid IDs or time");
        }
        validateActivityQuery(senderId, from, to);
        long fromMs = from.toEpochMilli();
        long toMs = to.toEpochMilli();
        String key = ActivityRedisKeys.relationship(senderId, recipientId);
        Set<String> relationships;
        try {
            relationships = redisTemplate.opsForZSet()
                                         .rangeByScore(key, fromMs, toMs);
        } catch (DataAccessException ex) {
            throw new IllegalStateException("Unable to retrieve transaction relationship details", ex);
        }
        if (relationships == null) {
            throw new IllegalStateException("Unexpected redis response");
        }
        List<ActivityTransactionRecord> records = retrieveRecord(relationships);
        long transactionCount = 0;
        BigDecimal totalAmount = BigDecimal.ZERO;
        for (ActivityTransactionRecord record : records) {
            transactionCount += 1;
            totalAmount = totalAmount.add(record.amount());
        }
        return new AccountRelationshipSnapshot(senderId, recipientId, transactionCount, totalAmount);
    }

    @Override
    public AccountSecurityActivitySnapshot getSecurityActivity(Integer accountId, Instant from, Instant to) {
        validateActivityQuery(accountId, from, to);
        long fromMs = from.toEpochMilli();
        long toMs = to.toEpochMilli();
        String incomingKey = ActivityRedisKeys.incoming(accountId);
        String outgoingKey = ActivityRedisKeys.outgoing(accountId);
        Set<String> incomingIds;
        Set<String> outgoingIds;
        try {
            incomingIds = redisTemplate.opsForZSet()
                                       .rangeByScore(incomingKey, fromMs, toMs);
            outgoingIds = redisTemplate.opsForZSet()
                                       .rangeByScore(outgoingKey, fromMs, toMs);
        } catch (DataAccessException ex) {
            throw new IllegalStateException("Unable to retrieve transaction details", ex);
        }
        if (incomingIds == null || outgoingIds == null) {
            throw new IllegalStateException("Unexpected redis response");
        }
        Set<String> combined = new HashSet<>();
        combined.addAll(incomingIds);
        combined.addAll(outgoingIds);
        List<ActivityTransactionRecord> records = retrieveRecord(combined);
        Set<Integer> distinctDeviceId = new HashSet<>();
        Set<String> distinctIpAddress = new HashSet<>();
        for (ActivityTransactionRecord record : records) {
            if (record.deviceId() != null) {
                distinctDeviceId.add(record.deviceId());
            }
            if (StringUtils.hasText(record.ipAddress())) {
                distinctIpAddress.add(record.ipAddress());
            }
        }
        List<String> distinctIpAddressList = distinctIpAddress.stream()
                                                              .toList();
        List<Integer> distinctDeviceIdList = distinctDeviceId.stream()
                                                             .toList();

        return new AccountSecurityActivitySnapshot(distinctDeviceIdList, distinctIpAddressList, records);
    }
}

