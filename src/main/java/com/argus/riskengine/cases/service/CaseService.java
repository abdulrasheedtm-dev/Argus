package com.argus.riskengine.cases.service;

import com.argus.riskengine.cases.dto.*;
import com.argus.riskengine.cases.mapper.CaseDetailResponseMapper;
import com.argus.riskengine.cases.mapper.CaseResponseMapper;
import com.argus.riskengine.cases.model.CaseEntity;
import com.argus.riskengine.cases.repository.CaseAlertRepository;
import com.argus.riskengine.cases.repository.CaseEventRepository;
import com.argus.riskengine.cases.repository.CaseRepository;
import com.argus.riskengine.common.exception.BadRequestException;
import com.argus.riskengine.common.exception.CaseNotFoundException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CaseService {
    private static final int MAX_SIZE = 100;
    private final CaseResponseMapper caseResponseMapper;
    private final CaseRepository caseRepository;
    private final CaseTransactionalWorker caseTransactionalWorker;
    private final CaseDetailResponseHelper caseDetailResponseHelper;

    public CaseService(CaseResponseMapper caseResponseMapper, CaseRepository caseRepository, CaseTransactionalWorker caseTransactionalWorker, CaseDetailResponseHelper caseDetailResponseHelper) {
        this.caseResponseMapper = caseResponseMapper;
        this.caseRepository = caseRepository;
        this.caseTransactionalWorker = caseTransactionalWorker;
        this.caseDetailResponseHelper = caseDetailResponseHelper;
    }

    public CaseResponse createCase(CaseCreateRequest request, Integer actorId) {
        return caseTransactionalWorker.createCase(request, actorId);
    }

    public CaseResponse assignCase(CaseAssignmentRequest request, Integer actorId, Integer caseId) {
        return caseTransactionalWorker.assignCase(request, actorId, caseId);
    }

    public CaseResponse updateCaseStatus(CaseStatusUpdateRequest request, Integer caseId, Integer actorId) {
        return caseTransactionalWorker.updateStatus(request, caseId, actorId);
    }

    public CaseDetailResponse linkAlert(CaseAlertLinkRequest request, Integer actorId, Integer caseId) {
        try {
            return caseTransactionalWorker.linkAlert(request, actorId, caseId);
        } catch (DataIntegrityViolationException ex) {
            CaseDetailResponse response = caseTransactionalWorker.checkIfPersisted(request, caseId);
            if (response != null) {
                return response;
            }
            throw ex;
        }
    }

    public CaseDetailResponse unLinkAlert(Integer alertId, Integer actorId, Integer caseId) {
        return caseTransactionalWorker.unlinkAlert(alertId, actorId, caseId);
    }

    public CaseEventResponse addInvestigationNotes(CaseInvestigationNoteRequest request, Integer caseId, Integer actorId) {
        return caseTransactionalWorker.addInvestigationNotes(request, caseId, actorId);
    }

    @Transactional(readOnly = true)
    public CaseResponse getCaseById(Integer caseId) {
        if (caseId == null || caseId <= 0) {
            throw new BadRequestException("Invalid get by id request");
        }
        CaseEntity caseEntity = caseRepository.findById(caseId)
                                              .orElseThrow(() -> new CaseNotFoundException("No case with this ID:" + caseId));
        return caseResponseMapper.mapCaseResponse(caseEntity);
    }

    @Transactional(readOnly = true)
    public CaseDetailResponse getCaseDetail(Integer caseId) {
        if (caseId == null || caseId <= 0) {
            throw new BadRequestException("Invalid get case detail request");
        }
        CaseEntity caseEntity = caseRepository.findById(caseId)
                                              .orElseThrow(() -> new CaseNotFoundException("No case found with this Id:" + caseId));
        return caseDetailResponseHelper.createResponse(caseId, caseEntity);
    }

    @Transactional(readOnly = true)
    public Page<CaseResponse> getAllCase(int number, int size) {
        if (number < 0 || size <= 0 || size > MAX_SIZE) {
            throw new BadRequestException("Invalid get all case request");
        }
        PageRequest pageRequest = PageRequest.of(number, size, Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id")));
        Page<CaseEntity> caseEntities = caseRepository.findAll(pageRequest);
        return caseEntities.map(caseResponseMapper::mapCaseResponse);
    }
}

