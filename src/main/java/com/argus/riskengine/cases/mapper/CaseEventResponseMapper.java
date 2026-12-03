package com.argus.riskengine.cases.mapper;

import com.argus.riskengine.cases.dto.CaseEventResponse;
import com.argus.riskengine.cases.model.CaseEventEntity;
import com.argus.riskengine.users.model.UserEntity;
import org.springframework.stereotype.Component;

@Component
public class CaseEventResponseMapper {

    public CaseEventResponse mapCaseEvent(CaseEventEntity caseEventEntity) {
        if (caseEventEntity == null) {
            throw new IllegalStateException("Invalid case event map request");
        }
        UserEntity user = caseEventEntity.getActor();
        if (user == null) {
            throw new IllegalStateException("Invalid case event map request");
        }
        Integer id = user.getId();
        if (id == null || id <= 0) {
            throw new IllegalStateException("Invalid case event map request");
        }
        return new CaseEventResponse(caseEventEntity.getId(), id, caseEventEntity.getEventType(), caseEventEntity.getEventDescription(), caseEventEntity.getCreatedAt());
    }
}
