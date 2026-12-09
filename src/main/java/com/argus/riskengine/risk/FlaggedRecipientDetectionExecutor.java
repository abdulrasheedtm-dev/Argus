package com.argus.riskengine.risk;

import com.argus.riskengine.risk.model.RiskEvaluationContext;
import com.argus.riskengine.risk.model.RiskSignal;
import com.argus.riskengine.risk.model.RiskSignalType;
import com.argus.riskengine.risk.model.RuleVersionSnapshot;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.*;

@Component
public class FlaggedRecipientDetectionExecutor implements RiskExecutor {
    @Override
    public RiskSignal evaluate(RiskEvaluationContext context, RuleVersionSnapshot ruleVersion) {
        if (context == null || ruleVersion == null || context.transaction()
                                                             .recipientId() == null) {
            throw new IllegalStateException("Invalid evaluation configuration");
        }
        Integer currentRecipientId = context.transaction()
                                            .recipientId();
        Object flaggedRecipientId = ruleVersion.configuration()
                                               .parameters()
                                               .get("flaggedRecipientIds");
        boolean flagged = false;
        BigDecimal conversion;
        int convertedValue;
        if (flaggedRecipientId instanceof Collection<?> col) {
            if (col.isEmpty()) {
                throw new IllegalStateException("Invalid evaluation configuration");
            }
            for (Object value : col) {
                if (value instanceof Number num) {
                    try {
                        conversion = new BigDecimal(num.toString());
                        convertedValue = conversion.intValueExact();
                    } catch (ArithmeticException | NumberFormatException ex) {
                        throw new IllegalStateException("Invalid evaluation configuration");
                    }
                    if (convertedValue <= 0) {
                        throw new IllegalStateException("Invalid evaluation configuration");
                    }
                    if (convertedValue == currentRecipientId) {
                        flagged = true;
                    }
                } else {
                    throw new IllegalStateException("Invalid evaluation configuration");
                }
            }
        } else {
            throw new IllegalStateException("Invalid evaluation configuration");
        }
        Map<String, Object> evidence = new HashMap<>();
        evidence.put("recipientId", currentRecipientId);
        evidence.put("flagged", flagged);
        if (flagged) {
            return RiskExecutorSupport.triggered(ruleVersion, RiskSignalType.FLAGGED_RECIPIENT, ruleVersion.configuration()
                                                                                                           .parameters(), evidence);
        } else {
            return RiskExecutorSupport.notTriggered(ruleVersion, RiskSignalType.FLAGGED_RECIPIENT);
        }
    }

    @Override
    public RiskSignalType supportedType() {
        return RiskSignalType.FLAGGED_RECIPIENT;
    }
}
