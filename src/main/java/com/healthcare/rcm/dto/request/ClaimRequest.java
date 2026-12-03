package com.healthcare.rcm.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
public class ClaimRequest {

    @NotNull(message = "Patient ID is required")
    private Long patientId;

    @NotNull(message = "Invoice ID is required")
    private Long invoiceId;

    @NotNull(message = "Policy ID is required")
    private Long policyId;

    @NotBlank(message = "ICD-10 diagnosis code is required")
    private String diagnosisCode;

    @NotBlank(message = "CPT procedure code is required")
    private String procedureCode;

    @NotNull(message = "Claim amount is required")
    @DecimalMin(value = "0.01", message = "Claim amount must be greater than 0")
    private BigDecimal claimAmount;
}
