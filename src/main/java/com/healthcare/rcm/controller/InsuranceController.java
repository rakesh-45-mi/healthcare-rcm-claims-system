package com.healthcare.rcm.controller;

import com.healthcare.rcm.dto.request.InsurancePolicyRequest;
import com.healthcare.rcm.dto.request.InsuranceProviderRequest;
import com.healthcare.rcm.dto.response.InsurancePolicyResponse;
import com.healthcare.rcm.dto.response.InsuranceProviderResponse;
import com.healthcare.rcm.service.InsuranceService;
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
@RequestMapping("/api/v1/insurance")
@RequiredArgsConstructor
@Tag(name = "Insurance", description = "Insurance providers and patient policy management")
public class InsuranceController {

    private final InsuranceService insuranceService;

    @PostMapping("/providers")
    @PreAuthorize("hasAnyRole('ADMIN', 'INSURANCE_STAFF')")
    @Operation(summary = "Register a new insurance provider")
    public ResponseEntity<InsuranceProviderResponse> createProvider(
            @Valid @RequestBody InsuranceProviderRequest request,
            Authentication auth
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(insuranceService.createProvider(request, auth.getName()));
    }

    @GetMapping("/providers")
    @Operation(summary = "List all insurance providers")
    public ResponseEntity<List<InsuranceProviderResponse>> listProviders() {
        return ResponseEntity.ok(insuranceService.listProviders());
    }

    @PostMapping("/policies")
    @PreAuthorize("hasAnyRole('ADMIN', 'INSURANCE_STAFF', 'BILLING_STAFF')")
    @Operation(summary = "Create and link an insurance policy to a patient")
    public ResponseEntity<InsurancePolicyResponse> createPolicy(
            @Valid @RequestBody InsurancePolicyRequest request,
            Authentication auth
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(insuranceService.createPolicy(request, auth.getName()));
    }

    @GetMapping("/policies/{id}")
    @Operation(summary = "Get an insurance policy by ID")
    public ResponseEntity<InsurancePolicyResponse> getPolicy(@PathVariable Long id) {
        return ResponseEntity.ok(insuranceService.getPolicyById(id));
    }

    @GetMapping("/patients/{patientId}/policies")
    @Operation(summary = "List all insurance policies for a patient")
    public ResponseEntity<List<InsurancePolicyResponse>> listPoliciesByPatient(@PathVariable Long patientId) {
        return ResponseEntity.ok(insuranceService.listPoliciesByPatient(patientId));
    }
}
