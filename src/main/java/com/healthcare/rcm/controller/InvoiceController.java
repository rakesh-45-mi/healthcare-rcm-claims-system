package com.healthcare.rcm.controller;

import com.healthcare.rcm.dto.request.InvoiceRequest;
import com.healthcare.rcm.dto.response.InvoiceResponse;
import com.healthcare.rcm.service.InvoiceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/invoices")
@RequiredArgsConstructor
@Tag(name = "Invoices & Billing", description = "Invoice creation, line items, totals, and billing status")
public class InvoiceController {

    private final InvoiceService invoiceService;

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'BILLING_STAFF')")
    @Operation(summary = "Create a new invoice with service line items")
    public ResponseEntity<InvoiceResponse> create(@Valid @RequestBody InvoiceRequest request, Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED).body(invoiceService.create(request, auth.getName()));
    }

    @GetMapping
    @Operation(summary = "List invoices with optional patientId or status filter")
    public ResponseEntity<Page<InvoiceResponse>> list(
            @RequestParam(required = false) Long patientId,
            @RequestParam(required = false) String status,
            @PageableDefault(size = 20, sort = "id") Pageable pageable
    ) {
        return ResponseEntity.ok(invoiceService.list(patientId, status, pageable));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get invoice details by ID")
    public ResponseEntity<InvoiceResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(invoiceService.getById(id));
    }
}
