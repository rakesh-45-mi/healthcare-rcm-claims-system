package com.healthcare.rcm.dto.request;

import lombok.Getter;
import lombok.Setter;

/**
 * Optional overrides forwarded to the Python FastAPI POST /analyze-denial endpoint.
 */
@Getter
@Setter
public class ClaimAnalysisRequest {
    private String denialCode;
    private String denialReason;
    private String cptDescription;
    private String priorAuthNumber;
    private String providerName;
    private String clinicalNotes;
    private Integer topKPolicies;
}
