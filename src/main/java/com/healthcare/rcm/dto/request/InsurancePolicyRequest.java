package com.healthcare.rcm.dto.request;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
public class InsurancePolicyRequest {

    @NotBlank(message = "Policy number is required")
    @Size(max = 80)
    private String policyNumber;

    @NotNull(message = "Patient ID is required")
    private Long patientId;

    @NotNull(message = "Provider ID is required")
    private Long providerId;

    @NotBlank(message = "Plan name is required")
    @Size(max = 120)
    private String planName;

    @NotNull(message = "Coverage percentage is required")
    @DecimalMin(value = "0.00")
    @DecimalMax(value = "100.00")
    private BigDecimal coveragePercentage;

    @NotNull(message = "Deductible amount is required")
    @DecimalMin(value = "0.00")
    private BigDecimal deductibleAmount;

    @DecimalMin(value = "0.00")
    private BigDecimal maxCoverageAmount;

    @NotNull(message = "Effective date is required")
    private LocalDate effectiveDate;

    @NotNull(message = "Expiration date is required")
    private LocalDate expirationDate;
}
