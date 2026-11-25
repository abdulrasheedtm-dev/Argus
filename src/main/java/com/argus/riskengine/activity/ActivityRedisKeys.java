package com.argus.riskengine.activity;

public class ActivityRedisKeys {

    private static final String COMMON_KEY = "argus:activity:v1:";

    public static String outgoing(Integer accountId) {
        return COMMON_KEY + "account:" + accountId + ":out";
    }

    public static String incoming(Integer accountId) {
        return COMMON_KEY + "account:" + accountId + ":in";
    }

    public static String relationship(Integer senderId, Integer recipientId) {
        return COMMON_KEY + "pair:" + senderId + ":" + recipientId;
    }

    public static String transactionDetails(String transactionId) {
        return COMMON_KEY + "transaction:" + transactionId;
    }
    
}
