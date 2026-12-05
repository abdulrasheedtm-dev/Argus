package com.argus.riskengine.cases.service;

import com.argus.riskengine.alerts.model.AlertEntity;
import com.argus.riskengine.cases.dto.CaseDetailResponse;
import com.argus.riskengine.cases.mapper.CaseDetailResponseMapper;
import com.argus.riskengine.cases.model.CaseAlertEntity;
import com.argus.riskengine.cases.model.CaseEntity;
import com.argus.riskengine.cases.model.CaseEventEntity;
import com.argus.riskengine.cases.repository.CaseAlertRepository;
import com.argus.riskengine.cases.repository.CaseEventRepository;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class CaseDetailResponseHelper {
    private final CaseEventRepository caseEventRepository;
    private final CaseAlertRepository caseAlertRepository;
    private final CaseDetailResponseMapper caseDetailResponseMapper;

    public CaseDetailResponseHelper(CaseEventRepository caseEventRepository, CaseAlertRepository caseAlertRepository, CaseDetailResponseMapper caseDetailResponseMapper) {
        this.caseAlertRepository = caseAlertRepository;
        this.caseEventRepository = caseEventRepository;
        this.caseDetailResponseMapper = caseDetailResponseMapper;
    }

    public CaseDetailResponse createResponse(Integer caseId, CaseEntity caseEntity) {
        List<CaseAlertEntity> caseAlertEntities = caseAlertRepository.findByCaseEntity_id(caseId);
        List<AlertEntity> alertEntities = new ArrayList<>();
        List<CaseEventEntity> caseEventEntities = caseEventRepository.findAllByCaseEntity_idOrderByCreatedAtAscIdAsc(caseId);
        for (CaseAlertEntity caseAlertEntity : caseAlertEntities) {
            alertEntities.add(caseAlertEntity.getAlert());
        }
        return caseDetailResponseMapper.mapCaseDetail(caseEntity, alertEntities, caseEventEntities);
    }
}
