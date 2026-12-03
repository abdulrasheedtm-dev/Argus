package com.argus.riskengine.cases.service;

import com.argus.riskengine.alerts.model.AlertEntity;
import com.argus.riskengine.alerts.repository.AlertRepository;
import com.argus.riskengine.cases.dto.*;
import com.argus.riskengine.cases.mapper.CaseEventResponseMapper;
import com.argus.riskengine.cases.mapper.CaseResponseMapper;
import com.argus.riskengine.cases.model.CaseAlertEntity;
import com.argus.riskengine.cases.model.CaseEntity;
import com.argus.riskengine.cases.model.CaseEventEntity;
import com.argus.riskengine.cases.repository.CaseAlertRepository;
import com.argus.riskengine.cases.repository.CaseEventRepository;
import com.argus.riskengine.cases.repository.CaseRepository;
import com.argus.riskengine.cases.util.CaseReferenceGenerator;
import com.argus.riskengine.common.enums.CaseEventType;
import com.argus.riskengine.common.enums.CaseStatus;
import com.argus.riskengine.common.enums.UserRole;
import com.argus.riskengine.common.exception.AlertNotFoundException;
import com.argus.riskengine.common.exception.BadRequestException;
import com.argus.riskengine.common.exception.CaseNotFoundException;
import com.argus.riskengine.common.exception.UserNotFoundException;
import com.argus.riskengine.users.model.UserEntity;
import com.argus.riskengine.users.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;


@Service
public class CaseTransactionalWorker {
    private final CaseResponseMapper caseResponseMapper;
    private final CaseEventResponseMapper caseEventResponseMapper;
    private final CaseRepository caseRepository;
    private final CaseEventRepository caseEventRepository;
    private final CaseAlertRepository caseAlertRepository;
    private final UserRepository userRepository;
    private final AlertRepository alertRepository;
    private final CaseDetailResponseHelper caseDetailResponseHelper;

    public CaseTransactionalWorker(CaseResponseMapper caseResponseMapper, CaseEventResponseMapper caseEventResponseMapper, CaseRepository caseRepository, CaseAlertRepository caseAlertRepository, CaseEventRepository caseEventRepository, UserRepository userRepository, AlertRepository alertRepository, CaseDetailResponseHelper caseDetailResponseHelper) {
        this.caseResponseMapper = caseResponseMapper;
        this.caseEventResponseMapper = caseEventResponseMapper;
        this.caseRepository = caseRepository;
        this.caseEventRepository = caseEventRepository;
        this.caseAlertRepository = caseAlertRepository;
        this.userRepository = userRepository;
        this.alertRepository = alertRepository;
        this.caseDetailResponseHelper = caseDetailResponseHelper;
    }

    @Transactional
    public CaseResponse createCase(CaseCreateRequest request, Integer actorId) {
        if (request == null || actorId == null || actorId <= 0) {
            throw new BadRequestException("Invalid create case request");
        }
        UserEntity user = userRepository.findById(actorId)
                                        .orElseThrow(() -> new UserNotFoundException("No user found with this  ID:" + actorId));
        String caseReference = CaseReferenceGenerator.generate();
        CaseEntity caseEntity = new CaseEntity();
        caseEntity.setCaseReference(caseReference);
        caseEntity.setTitle(request.title());
        caseEntity.setDescription(request.description());
        caseEntity.setPriority(request.priority());
        caseEntity.setStatus(CaseStatus.OPEN);
        caseEntity.setAssignedTo(null);
        caseRepository.save(caseEntity);
        CaseEventEntity caseEvent = new CaseEventEntity();
        caseEvent.setCaseEntity(caseEntity);
        caseEvent.setEventType(CaseEventType.CASE_CREATED);
        caseEvent.setActor(user);
        caseEvent.setEventDescription("Case Created");
        caseEventRepository.save(caseEvent);
        return caseResponseMapper.mapCaseResponse(caseEntity);
    }

    @Transactional
    public CaseResponse assignCase(CaseAssignmentRequest request, Integer actorId, Integer caseId) {
        if (request == null || request.id() == null || request.id() <= 0 || actorId == null || actorId <= 0 || caseId == null || caseId <= 0) {
            throw new BadRequestException("Invalid case assign request");
        }
        CaseEntity caseEntity = caseRepository.findForUpdateById(caseId)
                                              .orElseThrow(() -> new CaseNotFoundException("No case registered with this ID:" + caseId));
        UserEntity user = caseEntity.getAssignedTo();
        UserEntity actingUser = userRepository.findById(actorId)
                                              .orElseThrow(() -> new UserNotFoundException("No user found with this  ID:" + actorId));
        if (caseEntity.getStatus()
                      .equals(CaseStatus.CLOSED)) {
            throw new BadRequestException("Closed case cannot be assigned");
        }
        if (user != null && user.getId()
                                .equals(request.id())) {
            return caseResponseMapper.mapCaseResponse(caseEntity);
        }
        UserEntity assigningUser = userRepository.findById(request.id())
                                                 .orElseThrow(() -> new UserNotFoundException("No user found with this  ID:" + request.id()));
        if (!assigningUser.getRole()
                          .equals(UserRole.ADMIN) && !assigningUser.getRole()
                                                                   .equals(UserRole.ANALYST)) {
            throw new BadRequestException("Invalid role to assign case");
        }
        caseEntity.setAssignedTo(assigningUser);
        caseRepository.saveAndFlush(caseEntity);
        CaseEventEntity caseEvent = new CaseEventEntity();
        caseEvent.setCaseEntity(caseEntity);
        caseEvent.setEventType(CaseEventType.CASE_ASSIGNED);
        caseEvent.setActor(actingUser);
        caseEvent.setEventDescription("Case assigned to user Id:" + request.id());
        caseEventRepository.save(caseEvent);
        return caseResponseMapper.mapCaseResponse(caseEntity);
    }

    @Transactional
    public CaseResponse updateStatus(CaseStatusUpdateRequest request, Integer caseId, Integer actorId) {
        if (request == null || caseId == null || caseId <= 0 || actorId == null || actorId <= 0) {
            throw new BadRequestException("Invalid case update request");
        }
        CaseEntity caseEntity = caseRepository.findForUpdateById(caseId)
                                              .orElseThrow(() -> new CaseNotFoundException("No case registered with this ID:" + caseId));
        UserEntity user = userRepository.findById(actorId)
                                        .orElseThrow(() -> new UserNotFoundException("No user found with this  ID:" + actorId));
        if (caseEntity.getStatus()
                      .equals(request.status())) {
            return caseResponseMapper.mapCaseResponse(caseEntity);
        }
        if (caseEntity.getStatus()
                      .equals(CaseStatus.INVESTIGATING) && request.status()
                                                                  .equals(CaseStatus.OPEN)) {
            throw new BadRequestException("Invalid case update request");
        }
        if (caseEntity.getStatus()
                      .equals(CaseStatus.CLOSED) && request.status()
                                                           .equals(CaseStatus.OPEN)) {
            throw new BadRequestException("Invalid case update request");
        }
        if (caseEntity.getStatus()
                      .equals(CaseStatus.CLOSED) && request.status()
                                                           .equals(CaseStatus.INVESTIGATING)) {
            throw new BadRequestException("Invalid case update request");
        }
        if (request.status()
                   .equals(CaseStatus.CLOSED)) {
            caseEntity.setClosedAt(LocalDateTime.now());
            caseEntity.setStatus(request.status());
            CaseEventEntity caseEvent = new CaseEventEntity();
            caseEvent.setCaseEntity(caseEntity);
            caseEvent.setEventType(CaseEventType.CASE_CLOSED);
            caseEvent.setActor(user);
            caseEvent.setEventDescription("Case closed");
            caseRepository.saveAndFlush(caseEntity);
            caseEventRepository.save(caseEvent);
        }
        if (request.status()
                   .equals(CaseStatus.INVESTIGATING)) {
            CaseStatus existingStatus = caseEntity.getStatus();
            caseEntity.setStatus(request.status());
            CaseEventEntity caseEvent = new CaseEventEntity();
            caseEvent.setCaseEntity(caseEntity);
            caseEvent.setEventType(CaseEventType.STATUS_CHANGED);
            caseEvent.setActor(user);
            caseEvent.setEventDescription("Previous status:" + existingStatus + " New status:" + request.status());
            caseRepository.saveAndFlush(caseEntity);
            caseEventRepository.save(caseEvent);
        }
        return caseResponseMapper.mapCaseResponse(caseEntity);
    }

    @Transactional
    public CaseDetailResponse linkAlert(CaseAlertLinkRequest request, Integer actorId, Integer caseId) {
        if (request == null || request.alertId() == null || request.alertId() <= 0 || actorId == null || caseId == null || actorId <= 0 || caseId <= 0) {
            throw new BadRequestException("Invalid alert link request");
        }
        CaseEntity caseEntity = caseRepository.findForUpdateById(caseId)
                                              .orElseThrow(() -> new CaseNotFoundException("No case registered with this ID:" + caseId));
        if (caseEntity.getStatus()
                      .equals(CaseStatus.CLOSED)) {
            throw new BadRequestException("Closed case cannot be linked");
        }
        UserEntity user = userRepository.findById(actorId)
                                        .orElseThrow(() -> new UserNotFoundException("No user found with this  ID:" + actorId));
        CaseAlertEntity caseAlert = caseAlertRepository.findByAlert_id(request.alertId())
                                                       .orElse(null);
        CaseEntity existingCheck = null;
        if (caseAlert != null) {
            existingCheck = caseAlert.getCaseEntity();
        }
        if (existingCheck != null && caseAlert.getCaseEntity()
                                              .getId()
                                              .equals(caseId)) {

            return caseDetailResponseHelper.createResponse(caseId, caseEntity);
        }
        if (existingCheck != null) {
            throw new BadRequestException("Case already linked");
        }
        AlertEntity alertEntity = alertRepository.findForUpdateById(request.alertId())
                                                 .orElseThrow(() -> new AlertNotFoundException("No alert found with this Id:" + request.alertId()));
        CaseAlertEntity caseAlert1 = new CaseAlertEntity();
        caseAlert1.setAlert(alertEntity);
        caseAlert1.setCaseEntity(caseEntity);
        caseAlertRepository.saveAndFlush(caseAlert1);
        CaseEventEntity caseEvent = new CaseEventEntity();
        caseEvent.setCaseEntity(caseEntity);
        caseEvent.setActor(user);
        caseEvent.setEventType(CaseEventType.ALERT_LINKED);
        caseEvent.setEventDescription("Alert " + alertEntity.getId() + " Linked to case Id" + caseId);
        caseEventRepository.save(caseEvent);

        return caseDetailResponseHelper.createResponse(caseId, caseEntity);
    }

    @Transactional
    public CaseDetailResponse unlinkAlert(Integer alertId, Integer actorId, Integer caseId) {
        if (alertId == null || alertId <= 0 || actorId == null || caseId == null || actorId <= 0 || caseId <= 0) {
            throw new BadRequestException("Invalid alert link request");
        }
        CaseEntity caseEntity = caseRepository.findForUpdateById(caseId)
                                              .orElseThrow(() -> new CaseNotFoundException("No case registered with this ID:" + caseId));
        if (caseEntity.getStatus()
                      .equals(CaseStatus.CLOSED)) {
            throw new BadRequestException("Closed case cannot be unlinked");
        }
        CaseAlertEntity caseAlert = caseAlertRepository.findForUpdateByAlert_id(alertId)
                                                       .orElseThrow(() -> new AlertNotFoundException("No alert with this Id:" + alertId));
        CaseEntity caseEntity1 = caseAlert.getCaseEntity();
        if (caseEntity1 == null) {
            throw new IllegalStateException("Invalid alert relationship");
        }
        if (!caseEntity1.getId()
                        .equals(caseId)) {
            throw new BadRequestException("Invalid unlink request");
        }
        UserEntity user = userRepository.findById(actorId)
                                        .orElseThrow(() -> new UserNotFoundException("No user found with this  ID:" + actorId));
        caseAlertRepository.delete(caseAlert);
        CaseEventEntity caseEvent = new CaseEventEntity();
        caseEvent.setCaseEntity(caseEntity);
        caseEvent.setActor(user);
        caseEvent.setEventType(CaseEventType.ALERT_UNLINKED);
        caseEvent.setEventDescription("Alert:" + alertId + " unlinked from case Id:" + caseId);
        caseEventRepository.save(caseEvent);
        return caseDetailResponseHelper.createResponse(caseId, caseEntity);
    }

    @Transactional
    public CaseEventResponse addInvestigationNotes(CaseInvestigationNoteRequest request, Integer caseId, Integer actorId) {
        if (request == null || actorId == null || caseId == null || actorId <= 0 || caseId <= 0) {
            throw new BadRequestException("Invalid add notes request");
        }
        CaseEntity caseEntity = caseRepository.findForUpdateById(caseId)
                                              .orElseThrow(() -> new CaseNotFoundException("No case registered with this ID:" + caseId));
        UserEntity user = userRepository.findById(actorId)
                                        .orElseThrow(() -> new UserNotFoundException("No user found with this  ID:" + actorId));
        if (caseEntity.getStatus()
                      .equals(CaseStatus.CLOSED)) {
            throw new BadRequestException("Invalid add notes request");
        }
        CaseEventEntity caseEvent = new CaseEventEntity();
        caseEvent.setCaseEntity(caseEntity);
        caseEvent.setActor(user);
        caseEvent.setEventDescription(request.notes());
        caseEvent.setEventType(CaseEventType.INVESTIGATION_NOTE);
        return caseEventResponseMapper.mapCaseEvent(caseEventRepository.save(caseEvent));
    }

    @Transactional(readOnly = true)
    public CaseDetailResponse checkIfPersisted(CaseAlertLinkRequest request, Integer caseId) {
        if (request == null || request.alertId() == null || request.alertId() <= 0 || caseId == null || caseId <= 0) {
            throw new BadRequestException("Invalid alert link request");
        }
        CaseEntity caseEntity = caseRepository.findById(caseId)
                                              .orElseThrow(() -> new CaseNotFoundException("No case registered with this ID:" + caseId));
        CaseAlertEntity caseAlert = caseAlertRepository.findByAlert_id(request.alertId())
                                                       .orElse(null);
        CaseEntity existingCheck = null;
        if (caseAlert != null) {
            existingCheck = caseAlert.getCaseEntity();
        }
        CaseDetailResponse response = null;
        if (existingCheck != null && caseAlert.getCaseEntity()
                                              .getId()
                                              .equals(caseId)) {

            response = caseDetailResponseHelper.createResponse(caseId, caseEntity);
        }
        if (existingCheck != null) {
            throw new BadRequestException("Case already linked");
        }
        return response;
    }
}
