package com.argus.riskengine.cases.mapper;

import com.argus.riskengine.cases.dto.CaseResponse;
import com.argus.riskengine.cases.model.CaseEntity;
import com.argus.riskengine.users.model.UserEntity;
import org.springframework.stereotype.Component;

@Component
public class CaseResponseMapper {

    public CaseResponse mapCaseResponse(CaseEntity caseEntity) {
        if (caseEntity == null) {
            throw new IllegalStateException("Invalid case map request");
        }
        UserEntity user = caseEntity.getAssignedTo();
        Integer assignedTo = null;
        if (user != null) {
            assignedTo = user.getId();
            if (assignedTo == null || assignedTo <= 0) {
                throw new IllegalStateException("Invalid case map request");
            }
        }
        return new CaseResponse(caseEntity.getId(), caseEntity.getCaseReference(), caseEntity.getTitle(), caseEntity.getDescription(), caseEntity.getStatus(), caseEntity.getPriority(), assignedTo, caseEntity.getCreatedAt(), caseEntity.getUpdatedAt(), caseEntity.getClosedAt());
    }
}
    