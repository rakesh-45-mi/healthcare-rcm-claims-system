package com.healthcare.rcm.dto.response;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Getter
@Builder
public class InvoiceResponse {
    private final Long id;
    private final String invoiceNumber;
    private final Long patientId;
    private final String patientName;
    private final Long appointmentId;
    private final LocalDate issueDate;
    private final LocalDate dueDate;
    private final BigDecimal totalAmount;
    private final BigDecimal paidAmount;
    private final BigDecimal balanceDue;
    private final String status;
    private final String notes;
    private final List<InvoiceItemResponse> items;
    private final LocalDateTime createdAt;
}
