package com.healthcare.rcm.service;

import com.healthcare.rcm.dto.request.PaymentRequest;
import com.healthcare.rcm.dto.response.PaymentResponse;
import com.healthcare.rcm.entity.Claim;
import com.healthcare.rcm.entity.Invoice;
import com.healthcare.rcm.entity.Payment;
import com.healthcare.rcm.exception.BadRequestException;
import com.healthcare.rcm.exception.DuplicateResourceException;
import com.healthcare.rcm.exception.ResourceNotFoundException;
import com.healthcare.rcm.repository.ClaimRepository;
import com.healthcare.rcm.repository.InvoiceRepository;
import com.healthcare.rcm.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final InvoiceRepository invoiceRepository;
    private final ClaimRepository claimRepository;
    private final InvoiceService invoiceService;
    private final ClaimService claimService;
    private final AuditService auditService;

    @Transactional
    public PaymentResponse recordPayment(PaymentRequest request, String actor) {
        if (request.getIdempotencyKey() != null && !request.getIdempotencyKey().isBlank()
                && paymentRepository.existsByIdempotencyKey(request.getIdempotencyKey().trim())) {
            throw new DuplicateResourceException("Duplicate payment detected for idempotency key: " + request.getIdempotencyKey());
        }

        Invoice invoice = invoiceService.findEntity(request.getInvoiceId());
        BigDecimal remaining = invoice.getTotalAmount().subtract(invoice.getPaidAmount());
        if (request.getAmount().compareTo(remaining) > 0) {
            throw new BadRequestException("Payment amount (" + request.getAmount()
                    + ") exceeds remaining invoice balance (" + remaining + ").");
        }

        Claim claim = null;
        if (request.getClaimId() != null) {
            claim = claimService.findEntity(request.getClaimId());
            if (!claim.getInvoice().getId().equals(invoice.getId())) {
                throw new BadRequestException("Claim is not linked to the specified invoice.");
            }
        }

        String receiptNumber = "RCP-" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE)
                + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();

        Payment payment = Payment.builder()
                .receiptNumber(receiptNumber)
                .idempotencyKey(request.getIdempotencyKey() != null && !request.getIdempotencyKey().isBlank()
                        ? request.getIdempotencyKey().trim() : null)
                .invoice(invoice)
                .claim(claim)
                .amount(request.getAmount())
                .paymentMethod(request.getPaymentMethod().trim().toUpperCase())
                .paymentStatus("COMPLETED")
                .paymentDate(LocalDateTime.now())
                .referenceNumber(request.getReferenceNumber())
                .notes(request.getNotes())
                .build();

        Payment saved = paymentRepository.save(payment);

        BigDecimal newPaid = invoice.getPaidAmount().add(request.getAmount());
        invoice.setPaidAmount(newPaid);
        invoice.setStatus(newPaid.compareTo(invoice.getTotalAmount()) >= 0 ? "PAID" : "PARTIALLY_PAID");
        invoiceRepository.save(invoice);

        if (claim != null && "APPROVED".equals(claim.getStatus())) {
            claim.setStatus("PAID");
            claim.setStatusHistory((claim.getStatusHistory() == null ? "" : claim.getStatusHistory() + "\n")
                    + LocalDateTime.now() + " | PAID via receipt " + receiptNumber);
            claimRepository.save(claim);
        }

        auditService.record(actor, "PAYMENT_RECORDED", "PAYMENT", String.valueOf(saved.getId()),
                "Receipt: " + receiptNumber + ", Amount: " + request.getAmount());
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public PaymentResponse getReceipt(Long id) {
        Payment payment = paymentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found with id: " + id));
        return toResponse(payment);
    }

    @Transactional(readOnly = true)
    public List<PaymentResponse> listByInvoice(Long invoiceId) {
        return paymentRepository.findByInvoiceId(invoiceId).stream().map(this::toResponse).toList();
    }

    private PaymentResponse toResponse(Payment p) {
        return PaymentResponse.builder()
                .id(p.getId())
                .receiptNumber(p.getReceiptNumber())
                .idempotencyKey(p.getIdempotencyKey())
                .invoiceId(p.getInvoice().getId())
                .invoiceNumber(p.getInvoice().getInvoiceNumber())
                .claimId(p.getClaim() != null ? p.getClaim().getId() : null)
                .claimNumber(p.getClaim() != null ? p.getClaim().getClaimNumber() : null)
                .amount(p.getAmount())
                .paymentMethod(p.getPaymentMethod())
                .paymentStatus(p.getPaymentStatus())
                .paymentDate(p.getPaymentDate())
                .referenceNumber(p.getReferenceNumber())
                .notes(p.getNotes())
                .build();
    }
}
