package com.healthcare.rcm.dto.response;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Builder
public class ClaimResponse {
    private final Long id;
    private final String claimNumber;
    private final Long patientId;
    private final String patientName;
    private final Long invoiceId;
    private final String invoiceNumber;
    private final Long policyId;
    private final String policyNumber;
    private final String insuranceProviderName;
    private final String diagnosisCode;
    private final String procedureCode;
    private final BigDecimal claimAmount;
    private final BigDecimal approvedAmount;
    private final String status;
    private final LocalDate submittedDate;
    private final LocalDate adjudicatedDate;
    private final String denialReason;
    private final String statusHistory;
    private final LocalDateTime createdAt;
}
