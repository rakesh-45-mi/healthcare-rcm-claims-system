package com.healthcare.rcm.dto.response;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Builder
public class PaymentResponse {
    private final Long id;
    private final String receiptNumber;
    private final String idempotencyKey;
    private final Long invoiceId;
    private final String invoiceNumber;
    private final Long claimId;
    private final String claimNumber;
    private final BigDecimal amount;
    private final String paymentMethod;
    private final String paymentStatus;
    private final LocalDateTime paymentDate;
    private final String referenceNumber;
    private final String notes;
}
