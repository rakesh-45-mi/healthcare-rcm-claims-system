package com.healthcare.rcm.dto.response;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Builder
public class ClaimAnalysisResponse {
    private final Long id;
    private final Long claimId;
    private final String claimNumber;
    private final String prediction;
    private final BigDecimal riskScore;
    private final String explanation;
    private final String rawResponse;
    private final String analyzerServiceUrl;
    private final String analysisStatus;
    private final LocalDateTime analyzedAt;
}
