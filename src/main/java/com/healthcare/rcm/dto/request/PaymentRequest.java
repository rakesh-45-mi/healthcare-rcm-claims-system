package com.healthcare.rcm.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
public class PaymentRequest {

    @NotNull(message = "Invoice ID is required")
    private Long invoiceId;

    private Long claimId;

    @NotNull(message = "Payment amount is required")
    @DecimalMin(value = "0.01", message = "Payment amount must be greater than 0")
    private BigDecimal amount;

    @NotBlank(message = "Payment method is required (INSURANCE_EFT, CREDIT_CARD, ACH, CASH, CHECK)")
    private String paymentMethod;

    /**
     * Unique key supplied by the client to prevent accidental duplicate payment submissions.
     */
    private String idempotencyKey;

    private String referenceNumber;
    private String notes;
}
