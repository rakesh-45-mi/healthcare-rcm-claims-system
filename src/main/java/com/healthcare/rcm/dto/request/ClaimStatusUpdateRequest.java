package com.healthcare.rcm.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
public class ClaimStatusUpdateRequest {

    @NotBlank(message = "Status is required (SUBMITTED, UNDER_REVIEW, APPROVED, DENIED, PAID)")
    private String status;

    @DecimalMin(value = "0.00")
    private BigDecimal approvedAmount;

    private String denialReason;
}
