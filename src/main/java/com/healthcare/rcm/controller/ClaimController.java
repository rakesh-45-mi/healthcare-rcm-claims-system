package com.healthcare.rcm.controller;

import com.healthcare.rcm.dto.request.ClaimAnalysisRequest;
import com.healthcare.rcm.dto.request.ClaimRequest;
import com.healthcare.rcm.dto.request.ClaimStatusUpdateRequest;
import com.healthcare.rcm.dto.response.ClaimAnalysisResponse;
import com.healthcare.rcm.dto.response.ClaimResponse;
import com.healthcare.rcm.service.ClaimService;
import com.healthcare.rcm.service.PythonAnalyzerClient;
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

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/claims")
@RequiredArgsConstructor
@Tag(name = "Claims & AI Analysis", description = "Insurance claim submission, status lifecycle, and Python AI Denial Analyzer integration")
public class ClaimController {

    private final ClaimService claimService;
    private final PythonAnalyzerClient pythonAnalyzerClient;

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'BILLING_STAFF', 'INSURANCE_STAFF')")
    @Operation(summary = "Submit a new insurance claim")
    public ResponseEntity<ClaimResponse> submit(@Valid @RequestBody ClaimRequest request, Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED).body(claimService.submitClaim(request, auth.getName()));
    }

    @GetMapping
    @Operation(summary = "List claims with optional patientId or status filter")
    public ResponseEntity<Page<ClaimResponse>> list(
            @RequestParam(required = false) Long patientId,
            @RequestParam(required = false) String status,
            @PageableDefault(size = 20, sort = "id") Pageable pageable
    ) {
        return ResponseEntity.ok(claimService.list(patientId, status, pageable));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a claim by ID")
    public ResponseEntity<ClaimResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(claimService.getById(id));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN', 'INSURANCE_STAFF')")
    @Operation(summary = "Update claim status (SUBMITTED, UNDER_REVIEW, APPROVED, DENIED, PAID)")
    public ResponseEntity<ClaimResponse> updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody ClaimStatusUpdateRequest request,
            Authentication auth
    ) {
        return ResponseEntity.ok(claimService.updateStatus(id, request, auth.getName()));
    }

    @PostMapping("/{id}/analyze")
    @PreAuthorize("hasAnyRole('ADMIN', 'INSURANCE_STAFF', 'BILLING_STAFF')")
    @Operation(summary = "Analyze claim via Python FastAPI Denial Analyzer",
            description = "Calls POST /analyze-denial on the configured Python service and stores the result against the claim.")
    public ResponseEntity<ClaimAnalysisResponse> analyze(
            @PathVariable Long id,
            @RequestBody(required = false) ClaimAnalysisRequest overrides,
            Authentication auth
    ) {
        return ResponseEntity.ok(claimService.runAiAnalysis(id, overrides, auth.getName()));
    }

    @GetMapping("/{id}/analysis")
    @Operation(summary = "View saved AI analysis history for a claim")
    public ResponseEntity<List<ClaimAnalysisResponse>> getAnalyses(@PathVariable Long id) {
        return ResponseEntity.ok(claimService.getAnalyses(id));
    }

    @GetMapping("/analyzer/health")
    @Operation(summary = "Check connectivity to the Python FastAPI Denial Analyzer")
    public ResponseEntity<Map<String, Object>> analyzerHealth() {
        return ResponseEntity.ok(pythonAnalyzerClient.checkHealth());
    }
}
