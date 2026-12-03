package com.healthcare.rcm.controller;

import com.healthcare.rcm.dto.request.PaymentRequest;
import com.healthcare.rcm.dto.response.PaymentResponse;
import com.healthcare.rcm.service.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/payments")
@RequiredArgsConstructor
@Tag(name = "Payments", description = "Record payments, prevent duplicates, and retrieve receipts")
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'BILLING_STAFF')")
    @Operation(summary = "Record a payment against an invoice (and optional claim)")
    public ResponseEntity<PaymentResponse> record(@Valid @RequestBody PaymentRequest request, Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED).body(paymentService.recordPayment(request, auth.getName()));
    }

    @GetMapping("/{id}/receipt")
    @Operation(summary = "Retrieve a payment receipt by payment ID")
    public ResponseEntity<PaymentResponse> getReceipt(@PathVariable Long id) {
        return ResponseEntity.ok(paymentService.getReceipt(id));
    }

    @GetMapping("/invoice/{invoiceId}")
    @Operation(summary = "List all payments recorded for an invoice")
    public ResponseEntity<List<PaymentResponse>> listByInvoice(@PathVariable Long invoiceId) {
        return ResponseEntity.ok(paymentService.listByInvoice(invoiceId));
    }
}
