package com.healthcare.rcm.dto.response;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Builder
public class InsurancePolicyResponse {
    private final Long id;
    private final String policyNumber;
    private final Long patientId;
    private final String patientName;
    private final Long providerId;
    private final String providerName;
    private final String planName;
    private final BigDecimal coveragePercentage;
    private final BigDecimal deductibleAmount;
    private final BigDecimal maxCoverageAmount;
    private final LocalDate effectiveDate;
    private final LocalDate expirationDate;
    private final String status;
    private final LocalDateTime createdAt;
}
