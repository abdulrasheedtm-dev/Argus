package com.argus.riskengine.cases.mapper;

import com.argus.riskengine.alerts.dto.AlertResponse;
import com.argus.riskengine.alerts.mapper.AlertResponseMapper;
import com.argus.riskengine.alerts.model.AlertEntity;
import com.argus.riskengine.cases.dto.CaseDetailResponse;
import com.argus.riskengine.cases.dto.CaseEventResponse;
import com.argus.riskengine.cases.dto.CaseResponse;
import com.argus.riskengine.cases.model.CaseEntity;
import com.argus.riskengine.cases.model.CaseEventEntity;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class CaseDetailResponseMapper {
    private final AlertResponseMapper alertResponseMapper;
    private final CaseEventResponseMapper caseEventResponseMapper;
    private final CaseResponseMapper caseResponseMapper;

    public CaseDetailResponseMapper(AlertResponseMapper alertResponseMapper, CaseEventResponseMapper caseEventResponseMapper, CaseResponseMapper caseResponseMapper) {
        this.alertResponseMapper = alertResponseMapper;
        this.caseEventResponseMapper = caseEventResponseMapper;
        this.caseResponseMapper = caseResponseMapper;
    }

    public CaseDetailResponse mapCaseDetail(CaseEntity caseEntity, List<AlertEntity> alert, List<CaseEventEntity> caseEventEntities) {
        if (caseEntity == null) {
            throw new IllegalStateException("Invalid case detail map request");
        }
        if (alert == null) {
            throw new IllegalStateException("Invalid case detail map request");
        }
        if (caseEventEntities == null) {
            throw new IllegalStateException("Invalid case detail map request");
        }
        List<AlertResponse> alertResponses = alert.stream()
                                                  .map(alertResponseMapper::mapAlertResponse)
                                                  .toList();

        List<CaseEventResponse> caseEventResponses = caseEventEntities.stream()
                                                                      .map(caseEventResponseMapper::mapCaseEvent)
                                                                      .toList();
        CaseResponse caseResponse = caseResponseMapper.mapCaseResponse(caseEntity);
        return new CaseDetailResponse(caseResponse, alertResponses, caseEventResponses);
    }
}
