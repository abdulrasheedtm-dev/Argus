package com.argus.riskengine.groundtruth.service;

import com.argus.riskengine.common.exception.BadRequestException;
import com.argus.riskengine.groundtruth.dto.GroundTruthCreateRequest;
import com.argus.riskengine.groundtruth.dto.GroundTruthResponse;
import com.argus.riskengine.groundtruth.mapper.GroundTruthResponseMapper;
import com.argus.riskengine.groundtruth.model.GroundTruthEntity;
import com.argus.riskengine.groundtruth.repository.GroundTruthRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GroundTruthService {
    private static final int MAX_SIZE = 100;
    private final GroundTruthTransactionalWorker groundTruthTransactionalWorker;
    private final GroundTruthRepository groundTruthRepository;
    private final GroundTruthResponseMapper groundTruthResponseMapper;

    public GroundTruthService(GroundTruthTransactionalWorker groundTruthTransactionalWorker, GroundTruthRepository groundTruthRepository, GroundTruthResponseMapper groundTruthResponseMapper) {
        this.groundTruthTransactionalWorker = groundTruthTransactionalWorker;
        this.groundTruthRepository = groundTruthRepository;
        this.groundTruthResponseMapper = groundTruthResponseMapper;
    }

    public GroundTruthResponse createGroundTruth(GroundTruthCreateRequest request, Integer actorId) {
        try {
            return groundTruthTransactionalWorker.createGroundTruth(request, actorId);
        } catch (DataIntegrityViolationException ex) {
            GroundTruthResponse response = groundTruthTransactionalWorker.checkIfExists(request, actorId);
            if (response != null) {
                return response;
            }
            throw ex;
        }
    }

    @Transactional(readOnly = true)
    public Page<GroundTruthResponse> getAllGroundTruths(int number, int size) {
        if (number < 0 || size <= 0 || size > MAX_SIZE) {
            throw new BadRequestException("Invalid pagination details");
        }
        PageRequest pageRequest = PageRequest.of(number, size, Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id")));
        Page<GroundTruthEntity> groundTruthEntities = groundTruthRepository.findAll(pageRequest);
        return groundTruthEntities.map(groundTruthResponseMapper::mapGroundTruth);
    }
}
