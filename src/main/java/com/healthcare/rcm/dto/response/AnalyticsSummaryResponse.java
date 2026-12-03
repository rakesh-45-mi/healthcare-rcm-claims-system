package com.healthcare.rcm.dto.response;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@Builder
public class AnalyticsSummaryResponse {
    private final long totalPatients;
    private final long totalClaims;
    private final long approvedClaims;
    private final long deniedClaims;
    private final long pendingClaims;
    private final long paidClaims;
    private final BigDecimal totalBillingAmount;
    private final BigDecimal totalPaymentsAmount;
    private final double claimApprovalPercentage;
}
