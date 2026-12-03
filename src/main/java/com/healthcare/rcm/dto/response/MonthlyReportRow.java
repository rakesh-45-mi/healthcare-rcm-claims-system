package com.healthcare.rcm.dto.response;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@Builder
public class MonthlyReportRow {
    private final String month;
    private final long claimsCount;
    private final long approvedCount;
    private final long deniedCount;
    private final BigDecimal totalBilled;
    private final BigDecimal totalCollected;
}
