package com.argus.riskengine.users.bootstrap;


import com.argus.riskengine.risk.model.RiskSeverity;
import com.argus.riskengine.risk.model.RuleConfiguration;
import com.argus.riskengine.rules.model.RuleRequest;
import com.argus.riskengine.rules.repository.RuleRepository;
import com.argus.riskengine.rules.service.RuleManagementService;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;


import java.util.HashMap;
import java.util.Map;

@Component
public class DefaultRuleSeeder {
    private final RuleRepository ruleRepository;
    private final RuleManagementService ruleManagementService;
    private final ObjectMapper objectMapper;

    public DefaultRuleSeeder(RuleRepository ruleRepository, RuleManagementService ruleManagementService, ObjectMapper objectMapper) {
        this.ruleRepository = ruleRepository;
        this.ruleManagementService = ruleManagementService;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public void injectSeed(Integer userId, String ipAddress) {
        if (userId == null || userId <= 0 || !StringUtils.hasText(ipAddress)) {
            throw new IllegalStateException("[FATAL]:Failed to seed initial rules");
        }
        long count = ruleRepository.count();
        if (count != 0) {
            return;
        }
        Map<String, Object> velocityRuleConfig = new HashMap<>();
        velocityRuleConfig.put("windowSeconds", 60);
        velocityRuleConfig.put("maxTransactions", 5);
        velocityRuleConfig.put("score", 45);
        velocityRuleConfig.put("severity", RiskSeverity.HIGH);
        RuleConfiguration velocityRuleConfiguration = new RuleConfiguration(velocityRuleConfig);
        JsonNode velocityConfiguration = objectMapper.valueToTree(velocityRuleConfiguration);
        RuleRequest velocityRequest = new RuleRequest("VELOCITY_BURST", "VelocityBurst", "Detects rapid bursts of transactions exceeding normal frequency or volume thresholds", velocityConfiguration.deepCopy());
        ruleManagementService.createRule(velocityRequest, userId, ipAddress);

        Map<String, Object> fanOutRuleConfig = new HashMap<>();
        fanOutRuleConfig.put("windowSeconds", 600);
        fanOutRuleConfig.put("maxRecipients", 5);
        fanOutRuleConfig.put("score", 40);
        fanOutRuleConfig.put("severity", RiskSeverity.MEDIUM);
        RuleConfiguration fanOutRuleConfiguration = new RuleConfiguration(fanOutRuleConfig);
        JsonNode fanOutConfiguration = objectMapper.valueToTree(fanOutRuleConfiguration);
        RuleRequest fanOutRequest = new RuleRequest("FAN_OUT", "FanOut", "Flags one account rapidly dispersing funds to many distinct recipients", fanOutConfiguration.deepCopy());
        ruleManagementService.createRule(fanOutRequest, userId, ipAddress);


        Map<String, Object> fanInRuleConfig = new HashMap<>();
        fanInRuleConfig.put("windowSeconds", 600);
        fanInRuleConfig.put("maxSenders", 5);
        fanInRuleConfig.put("score", 40);
        fanInRuleConfig.put("severity", RiskSeverity.MEDIUM);
        RuleConfiguration fanInRuleConfiguration = new RuleConfiguration(fanInRuleConfig);
        JsonNode fanInConfiguration = objectMapper.valueToTree(fanInRuleConfiguration);
        RuleRequest fanInRequest = new RuleRequest("FAN_IN", "FanIn", "Flags multiple senders consolidating funds into one destination account", fanInConfiguration.deepCopy());
        ruleManagementService.createRule(fanInRequest, userId, ipAddress);

        Map<String, Object> structuringRuleConfig = new HashMap<>();
        structuringRuleConfig.put("windowSeconds", 82800);
        structuringRuleConfig.put("lowerLimit", 90000);
        structuringRuleConfig.put("upperLimit", 100000);
        structuringRuleConfig.put("minCount", 3);
        structuringRuleConfig.put("score", 50);
        structuringRuleConfig.put("severity", RiskSeverity.HIGH);
        RuleConfiguration structuringRuleConfiguration = new RuleConfiguration(structuringRuleConfig);
        JsonNode structuringConfiguration = objectMapper.valueToTree(structuringRuleConfiguration);
        RuleRequest structuringRequest = new RuleRequest("STRUCTURING", "Structuring", "Detects split transactions designed to stay just below reporting or review limits", structuringConfiguration.deepCopy());
        ruleManagementService.createRule(structuringRequest, userId, ipAddress);


        Map<String, Object> newPayeeHighAmountRuleConfig = new HashMap<>();
        newPayeeHighAmountRuleConfig.put("windowSeconds", 82800);
        newPayeeHighAmountRuleConfig.put("amountThreshold", 10000);
        newPayeeHighAmountRuleConfig.put("score", 35);
        newPayeeHighAmountRuleConfig.put("severity", RiskSeverity.MEDIUM);
        RuleConfiguration newPayeeHighAmountRuleConfiguration = new RuleConfiguration(newPayeeHighAmountRuleConfig);
        JsonNode newPayeeHighAmountConfiguration = objectMapper.valueToTree(newPayeeHighAmountRuleConfiguration);
        RuleRequest newPayeeHighAmountRequest = new RuleRequest("NEW_PAYEE_HIGH_AMOUNT", "NewPayeeHighAmount", "Flags high-value transfers sent to a first-time or newly added payee", newPayeeHighAmountConfiguration.deepCopy());
        ruleManagementService.createRule(newPayeeHighAmountRequest, userId, ipAddress);


        Map<String, Object> accountTakeoverRuleConfig = new HashMap<>();
        accountTakeoverRuleConfig.put("windowSeconds", 82800);
        accountTakeoverRuleConfig.put("minAmount", 15000);
        accountTakeoverRuleConfig.put("score", 60);
        accountTakeoverRuleConfig.put("severity", RiskSeverity.CRITICAL);
        RuleConfiguration accountTakeoverRuleConfiguration = new RuleConfiguration(accountTakeoverRuleConfig);
        JsonNode accountTakeoverConfiguration = objectMapper.valueToTree(accountTakeoverRuleConfiguration);
        RuleRequest accountTakeoverRequest = new RuleRequest("ACCOUNT_TAKEOVER", "AccountTakeover", "Detects suspicious device, location, or behavior changes indicating unauthorized access", accountTakeoverConfiguration.deepCopy());
        ruleManagementService.createRule(accountTakeoverRequest, userId, ipAddress);


        Map<String, Object> flaggedRecipientRuleConfig = new HashMap<>();
        int[] ids = {1091, 1092, 1093, 1094, 1095, 1096, 1097, 1098, 1099, 1100};
        flaggedRecipientRuleConfig.put("flaggedRecipientIds", ids);
        flaggedRecipientRuleConfig.put("score", 80);
        flaggedRecipientRuleConfig.put("severity", RiskSeverity.CRITICAL);
        RuleConfiguration flaggedRecipientRuleConfiguration = new RuleConfiguration(flaggedRecipientRuleConfig);
        JsonNode flaggedRecipientConfiguration = objectMapper.valueToTree(flaggedRecipientRuleConfiguration);
        RuleRequest flaggedRecipientRequest = new RuleRequest("FLAGGED_RECIPIENT", "FlaggedRecipient", "Flags transfers to recipients linked to known fraud, mule activity, or watchlist", flaggedRecipientConfiguration.deepCopy());
        ruleManagementService.createRule(flaggedRecipientRequest, userId, ipAddress);
    }
}
