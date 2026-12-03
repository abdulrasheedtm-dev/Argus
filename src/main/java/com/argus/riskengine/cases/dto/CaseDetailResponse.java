package com.argus.riskengine.cases.dto;

import com.argus.riskengine.alerts.dto.AlertResponse;


import java.util.List;

public record CaseDetailResponse(CaseResponse response, List<AlertResponse> alertResponses,
                                 List<CaseEventResponse> caseEventResponses) {
    public CaseDetailResponse {
        if (alertResponses == null || response == null) {
            throw new IllegalStateException("Invalid case detail response");
        }
        if (caseEventResponses == null) {
            throw new IllegalStateException("Invalid case detail response");
        }
        alertResponses = List.copyOf(alertResponses);
        caseEventResponses = List.copyOf(caseEventResponses);
    }
}
