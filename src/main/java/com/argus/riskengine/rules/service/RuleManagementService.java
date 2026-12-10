package com.argus.riskengine.rules.service;

import com.argus.riskengine.audit.AuditLogger;
import com.argus.riskengine.audit.model.AuditEvent;
import com.argus.riskengine.common.exception.BadRequestException;
import com.argus.riskengine.common.exception.ConflictException;
import com.argus.riskengine.common.exception.RuleNotFoundException;
import com.argus.riskengine.common.exception.UserNotFoundException;
import com.argus.riskengine.risk.model.RuleConfiguration;
import com.argus.riskengine.risk.model.RuleVersionSnapshot;
import com.argus.riskengine.rules.model.RuleEntity;
import com.argus.riskengine.rules.model.RuleRequest;
import com.argus.riskengine.rules.model.RuleVersionEntity;
import com.argus.riskengine.rules.repository.RuleRepository;
import com.argus.riskengine.rules.repository.RuleVersionRepository;
import com.argus.riskengine.users.model.UserEntity;
import com.argus.riskengine.users.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class RuleManagementService {
    private static final int MAX_LENGTH = 100;
    private final RuleRepository ruleRepository;
    private final RuleVersionRepository ruleVersionRepository;
    private final UserRepository userRepository;
    private final AuditLogger auditLogger;
    private final ObjectMapper objectMapper;

    public RuleManagementService(RuleRepository ruleRepository, RuleVersionRepository ruleVersionRepository, UserRepository userRepository, AuditLogger auditLogger, ObjectMapper objectMapper) {
        this.ruleRepository = ruleRepository;
        this.ruleVersionRepository = ruleVersionRepository;
        this.userRepository = userRepository;
        this.auditLogger = auditLogger;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public Integer createRule(RuleRequest request, Integer actorUserId, String ipAddress) {
        if (request == null) {
            throw new BadRequestException("Invalid request");
        }
        if (actorUserId == null || actorUserId <= 0) {
            throw new BadRequestException("Invalid rule creation request");
        }
        UserEntity userEntity = userRepository.findById(actorUserId)
                                              .orElseThrow(() -> new UserNotFoundException("No user found with this ID:" + actorUserId));
        Optional<RuleEntity> rule = ruleRepository.findByRuleCode(request.ruleCode());
        if (rule.isPresent()) {
            throw new ConflictException("Rule code already exists");
        }
        RuleEntity ruleEntity = new RuleEntity();
        ruleEntity.setRuleCode(request.ruleCode());
        ruleEntity.setRuleName(request.ruleName());
        ruleEntity.setEnabled(true);
        ruleEntity.setDescription(request.description());
        ruleRepository.save(ruleEntity);
        RuleVersionEntity ruleVersion = new RuleVersionEntity();
        ruleVersion.setCreatedBy(userEntity);
        ruleVersion.setRule(ruleEntity);
        ruleVersion.setVersion(1);
        ruleVersion.setConfiguration(request.configuration()
                                            .deepCopy());
        ruleVersion = ruleVersionRepository.save(ruleVersion);
        ruleEntity.setActiveVersionId(ruleVersion.getId());
        ObjectNode details = objectMapper.createObjectNode();
        details.put("ruleCode", ruleEntity.getRuleCode());
        details.put("ruleName", ruleEntity.getRuleName());
        details.put("version", ruleVersion.getVersion());
        AuditEvent event = new AuditEvent(actorUserId, "RULE_CREATED", "RULE", String.valueOf(ruleEntity.getId()), details, ipAddress);
        auditLogger.log(event);
        return ruleEntity.getId();
    }

    @Transactional
    public Integer updateRuleConfiguration(String ruleCode, JsonNode newConfiguration, Integer actorUserId, String ipAddress) {
        if (actorUserId == null || actorUserId <= 0) {
            throw new BadRequestException("Invalid rule configuration update request");
        }
        if (!StringUtils.hasText(ruleCode)) {
            throw new BadRequestException("Invalid rule code");
        }
        if (newConfiguration == null || !newConfiguration.isObject() || newConfiguration.isEmpty()) {
            throw new BadRequestException("Invalid configuration");
        }
        UserEntity userEntity = userRepository.findById(actorUserId)
                                              .orElseThrow(() -> new UserNotFoundException("No user found with this ID:" + actorUserId));
        RuleEntity existingRule = ruleRepository.findForUpdateByRuleCode(ruleCode.trim())
                                                .orElseThrow(() -> new RuleNotFoundException("No rule found"));
        if (existingRule.getActiveVersion() == null) {
            throw new IllegalStateException("Invalid rule version data");
        }
        if (existingRule.getActiveVersion()
                        .getId() == null || existingRule.getActiveVersion()
                                                        .getId() <= 0) {
            throw new IllegalStateException("Invalid rule id");
        }
        if (existingRule.getActiveVersion()
                        .getVersion() == null || existingRule.getActiveVersion()
                                                             .getVersion() <= 0) {
            throw new IllegalStateException("Invalid rule version");
        }

        Integer currentVersion = existingRule.getActiveVersion()
                                             .getVersion();
        Integer nextVersion = currentVersion + 1;
        RuleVersionEntity newRuleVersion = new RuleVersionEntity();
        newRuleVersion.setConfiguration(newConfiguration.deepCopy());
        newRuleVersion.setRule(existingRule);
        newRuleVersion.setVersion(nextVersion);
        newRuleVersion.setCreatedBy(userEntity);
        newRuleVersion = ruleVersionRepository.save(newRuleVersion);
        existingRule.setActiveVersionId(newRuleVersion.getId());
        ObjectNode details = objectMapper.createObjectNode();
        details.put("ruleCode", existingRule.getRuleCode());
        details.put("ruleName", existingRule.getRuleName());
        details.put("before", currentVersion);
        details.put("after", nextVersion);
        AuditEvent event = new AuditEvent(actorUserId, "RULE_CONFIGURATION_VERSION_CREATED", "RULE", String.valueOf(existingRule.getId()), details, ipAddress);
        auditLogger.log(event);
        return existingRule.getId();
    }

    @Transactional
    public void changeStatus(boolean enabled, String ruleCode, Integer actorUserId, String ipAddress) {
        if (actorUserId == null || actorUserId <= 0) {
            throw new BadRequestException("Invalid rule change request");
        }
        if (!StringUtils.hasText(ruleCode)) {
            throw new BadRequestException("Invalid rule code");
        }
        userRepository.findById(actorUserId)
                      .orElseThrow(() -> new UserNotFoundException("No user found with this ID:" + actorUserId));
        RuleEntity rule = ruleRepository.findByRuleCode(ruleCode.trim())
                                        .orElseThrow(() -> new RuleNotFoundException("No rule found"));
        boolean currentStatus = rule.isEnabled();
        if (rule.isEnabled() == enabled) {
            return;
        }
        ObjectNode details = objectMapper.createObjectNode();
        details.put("ruleCode", rule.getRuleCode());
        details.put("ruleName", rule.getRuleName());
        details.put("before", currentStatus);
        details.put("after", enabled);
        rule.setEnabled(enabled);
        AuditEvent event = new AuditEvent(actorUserId, "RULE_STATUS_CHANGED", "RULE", String.valueOf(rule.getId()), details, ipAddress);
        auditLogger.log(event);
    }

    @Transactional(readOnly = true)
    public Page<RuleEntity> getAllRules(int number, int size) {
        if (number < 0 || size <= 0 || size > MAX_LENGTH) {
            throw new BadRequestException("Invalid pagination data");
        }
        PageRequest request = PageRequest.of(number, size, Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id")));
        return ruleRepository.findAll(request);
    }

    @Transactional(readOnly = true)
    public Page<RuleVersionEntity> getAllRuleVersions(int number, int size) {
        if (number < 0 || size <= 0 || size > MAX_LENGTH) {
            throw new BadRequestException("Invalid pagination data");
        }
        PageRequest request = PageRequest.of(number, size, Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id")));
        return ruleVersionRepository.findAll(request);
    }

    private RuleConfiguration configuration(JsonNode request) {
        if (request == null) {
            throw new BadRequestException("Invalid request");
        }
        if (!request.isObject()) {
            throw new BadRequestException("Invalid object");
        }
        Map<String, Object> configuration = objectMapper.convertValue(request, new TypeReference<Map<String, Object>>() {
        });
        return new RuleConfiguration(configuration);
    }

    @Transactional(readOnly = true)
    public List<RuleVersionSnapshot> getActiveRules() {
        List<RuleEntity> entities = ruleRepository.findByEnabledTrue();
        List<RuleVersionSnapshot> ruleVersionSnapshots = new ArrayList<>();
        for (RuleEntity entity : entities) {
            RuleVersionEntity activeVersion = entity.getActiveVersion();
            if (activeVersion == null) {
                throw new IllegalStateException("Enabled rule has not active version");
            }
            if (!activeVersion.getRule()
                              .getId()
                              .equals(entity.getId())) {
                throw new IllegalStateException("Active version belongs to another rule");
            }
            Integer versionNumber = activeVersion.getVersion();
            Integer versionId = activeVersion.getId();
            if (versionNumber == null || versionNumber <= 0) {
                throw new IllegalStateException("Invalid active version");
            }
            if (versionId == null || versionId <= 0) {
                throw new IllegalStateException("Invalid active version id");
            }
            ruleVersionSnapshots.add(new RuleVersionSnapshot(versionId, entity.getRuleCode(), versionNumber, configuration(activeVersion.getConfiguration())));
        }
        return List.copyOf(ruleVersionSnapshots);
    }

}

