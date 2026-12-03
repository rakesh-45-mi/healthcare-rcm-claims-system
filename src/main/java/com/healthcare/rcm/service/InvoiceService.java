package com.healthcare.rcm.service;

import com.healthcare.rcm.dto.request.InvoiceItemRequest;
import com.healthcare.rcm.dto.request.InvoiceRequest;
import com.healthcare.rcm.dto.response.InvoiceItemResponse;
import com.healthcare.rcm.dto.response.InvoiceResponse;
import com.healthcare.rcm.entity.Appointment;
import com.healthcare.rcm.entity.Invoice;
import com.healthcare.rcm.entity.InvoiceItem;
import com.healthcare.rcm.entity.Patient;
import com.healthcare.rcm.exception.BadRequestException;
import com.healthcare.rcm.exception.ResourceNotFoundException;
import com.healthcare.rcm.repository.InvoiceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class InvoiceService {

    private final InvoiceRepository invoiceRepository;
    private final PatientService patientService;
    private final AppointmentService appointmentService;
    private final AuditService auditService;

    @Transactional
    public InvoiceResponse create(InvoiceRequest request, String actor) {
        Patient patient = patientService.findEntity(request.getPatientId());
        Appointment appointment = null;
        if (request.getAppointmentId() != null) {
            appointment = appointmentService.findEntity(request.getAppointmentId());
        }

        LocalDate issueDate = request.getIssueDate() != null ? request.getIssueDate() : LocalDate.now();
        if (request.getDueDate().isBefore(issueDate)) {
            throw new BadRequestException("Invoice due date cannot be before issue date.");
        }

        String invoiceNumber = "INV-" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE)
                + "-" + UUID.randomUUID().toString().substring(0, 4).toUpperCase();

        Invoice invoice = Invoice.builder()
                .invoiceNumber(invoiceNumber)
                .patient(patient)
                .appointment(appointment)
                .issueDate(issueDate)
                .dueDate(request.getDueDate())
                .paidAmount(BigDecimal.ZERO)
                .status(request.getDueDate().isBefore(LocalDate.now()) ? "OVERDUE" : "PENDING")
                .notes(request.getNotes())
                .build();

        BigDecimal total = BigDecimal.ZERO;
        for (InvoiceItemRequest itemReq : request.getItems()) {
            BigDecimal lineTotal = itemReq.getUnitPrice().multiply(BigDecimal.valueOf(itemReq.getQuantity()));
            total = total.add(lineTotal);
            InvoiceItem item = InvoiceItem.builder()
                    .invoice(invoice)
                    .serviceCode(itemReq.getServiceCode())
                    .description(itemReq.getDescription().trim())
                    .quantity(itemReq.getQuantity())
                    .unitPrice(itemReq.getUnitPrice())
                    .lineTotal(lineTotal)
                    .build();
            invoice.getItems().add(item);
        }
        invoice.setTotalAmount(total);

        Invoice saved = invoiceRepository.save(invoice);
        auditService.record(actor, "INVOICE_CREATED", "INVOICE", String.valueOf(saved.getId()),
                "Number: " + invoiceNumber + ", Total: " + total);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public Page<InvoiceResponse> list(Long patientId, String status, Pageable pageable) {
        Page<Invoice> page;
        if (patientId != null) {
            page = invoiceRepository.findByPatientId(patientId, pageable);
        } else if (status != null && !status.isBlank()) {
            page = invoiceRepository.findByStatus(status.trim().toUpperCase(), pageable);
        } else {
            page = invoiceRepository.findAll(pageable);
        }
        return page.map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public InvoiceResponse getById(Long id) {
        return toResponse(findEntity(id));
    }

    public Invoice findEntity(Long id) {
        return invoiceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Invoice not found with id: " + id));
    }

    private InvoiceResponse toResponse(Invoice inv) {
        BigDecimal balance = inv.getTotalAmount().subtract(inv.getPaidAmount());
        String effectiveStatus = inv.getStatus();
        if (!"PAID".equals(effectiveStatus) && inv.getDueDate().isBefore(LocalDate.now()) && balance.compareTo(BigDecimal.ZERO) > 0) {
            effectiveStatus = "OVERDUE";
        }

        List<InvoiceItemResponse> itemResponses = inv.getItems().stream()
                .map(i -> InvoiceItemResponse.builder()
                        .id(i.getId())
                        .serviceCode(i.getServiceCode())
                        .description(i.getDescription())
                        .quantity(i.getQuantity())
                        .unitPrice(i.getUnitPrice())
                        .lineTotal(i.getLineTotal())
                        .build())
                .toList();

        return InvoiceResponse.builder()
                .id(inv.getId())
                .invoiceNumber(inv.getInvoiceNumber())
                .patientId(inv.getPatient().getId())
                .patientName(inv.getPatient().getFirstName() + " " + inv.getPatient().getLastName())
                .appointmentId(inv.getAppointment() != null ? inv.getAppointment().getId() : null)
                .issueDate(inv.getIssueDate())
                .dueDate(inv.getDueDate())
                .totalAmount(inv.getTotalAmount())
                .paidAmount(inv.getPaidAmount())
                .balanceDue(balance)
                .status(effectiveStatus)
                .notes(inv.getNotes())
                .items(itemResponses)
                .createdAt(inv.getCreatedAt())
                .build();
    }
}
