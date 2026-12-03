package com.healthcare.rcm.service;

import com.healthcare.rcm.dto.request.ClaimAnalysisRequest;
import com.healthcare.rcm.dto.request.ClaimRequest;
import com.healthcare.rcm.dto.request.ClaimStatusUpdateRequest;
import com.healthcare.rcm.dto.response.ClaimAnalysisResponse;
import com.healthcare.rcm.dto.response.ClaimResponse;
import com.healthcare.rcm.entity.*;
import com.healthcare.rcm.exception.BadRequestException;
import com.healthcare.rcm.exception.ResourceNotFoundException;
import com.healthcare.rcm.repository.ClaimAnalysisRepository;
import com.healthcare.rcm.repository.ClaimRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ClaimService {

    private static final Set<String> VALID_STATUSES = Set.of("SUBMITTED", "UNDER_REVIEW", "APPROVED", "DENIED", "PAID");

    private final ClaimRepository claimRepository;
    private final ClaimAnalysisRepository claimAnalysisRepository;
    private final PatientService patientService;
    private final InvoiceService invoiceService;
    private final InsuranceService insuranceService;
    private final PythonAnalyzerClient pythonAnalyzerClient;
    private final AuditService auditService;

    @Transactional
    public ClaimResponse submitClaim(ClaimRequest request, String actor) {
        Patient patient = patientService.findEntity(request.getPatientId());
        Invoice invoice = invoiceService.findEntity(request.getInvoiceId());
        InsurancePolicy policy = insuranceService.findPolicyEntity(request.getPolicyId());

        if (!invoice.getPatient().getId().equals(patient.getId())) {
            throw new BadRequestException("Invoice does not belong to the specified patient.");
        }
        if (!policy.getPatient().getId().equals(patient.getId())) {
            throw new BadRequestException("Insurance policy does not belong to the specified patient.");
        }
        if (!"ACTIVE".equalsIgnoreCase(policy.getStatus())) {
            throw new BadRequestException("Insurance policy is not ACTIVE.");
        }
        if (request.getClaimAmount().compareTo(invoice.getTotalAmount()) > 0) {
            throw new BadRequestException("Claim amount cannot exceed invoice total (" + invoice.getTotalAmount() + ").");
        }

        String claimNumber = "CLM-" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE)
                + "-" + UUID.randomUUID().toString().substring(0, 4).toUpperCase();

        String initialHistory = LocalDateTime.now() + " | SUBMITTED by " + actor;

        Claim claim = Claim.builder()
                .claimNumber(claimNumber)
                .patient(patient)
                .invoice(invoice)
                .policy(policy)
                .diagnosisCode(request.getDiagnosisCode().trim().toUpperCase())
                .procedureCode(request.getProcedureCode().trim().toUpperCase())
                .claimAmount(request.getClaimAmount())
                .status("SUBMITTED")
                .submittedDate(LocalDate.now())
                .statusHistory(initialHistory)
                .build();

        Claim saved = claimRepository.save(claim);
        auditService.record(actor, "CLAIM_SUBMITTED", "CLAIM", String.valueOf(saved.getId()),
                "Number: " + claimNumber + ", Amount: " + saved.getClaimAmount());
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public Page<ClaimResponse> list(Long patientId, String status, Pageable pageable) {
        Page<Claim> page;
        if (patientId != null) {
            page = claimRepository.findByPatientId(patientId, pageable);
        } else if (status != null && !status.isBlank()) {
            page = claimRepository.findByStatus(status.trim().toUpperCase(), pageable);
        } else {
            page = claimRepository.findAll(pageable);
        }
        return page.map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public ClaimResponse getById(Long id) {
        return toResponse(findEntity(id));
    }

    @Transactional
    public ClaimResponse updateStatus(Long id, ClaimStatusUpdateRequest request, String actor) {
        String newStatus = request.getStatus().trim().toUpperCase();
        if (!VALID_STATUSES.contains(newStatus)) {
            throw new BadRequestException("Invalid claim status. Allowed: " + VALID_STATUSES);
        }

        Claim claim = findEntity(id);
        claim.setStatus(newStatus);
        if ("APPROVED".equals(newStatus)) {
            claim.setApprovedAmount(request.getApprovedAmount() != null ? request.getApprovedAmount() : claim.getClaimAmount());
            claim.setAdjudicatedDate(LocalDate.now());
        } else if ("DENIED".equals(newStatus)) {
            claim.setDenialReason(request.getDenialReason() != null ? request.getDenialReason() : "Denied by payer");
            claim.setAdjudicatedDate(LocalDate.now());
        }

        String entry = LocalDateTime.now() + " | " + newStatus + " by " + actor
                + (request.getDenialReason() != null ? " (" + request.getDenialReason() + ")" : "");
        claim.setStatusHistory((claim.getStatusHistory() == null ? "" : claim.getStatusHistory() + "\n") + entry);

        Claim saved = claimRepository.save(claim);
        auditService.record(actor, "CLAIM_STATUS_UPDATED", "CLAIM", String.valueOf(id), "Status: " + newStatus);
        return toResponse(saved);
    }

    @Transactional
    public ClaimAnalysisResponse runAiAnalysis(Long claimId, ClaimAnalysisRequest overrides, String actor) {
        Claim claim = findEntity(claimId);
        ClaimAnalysis analysis = pythonAnalyzerClient.analyzeClaim(claim, overrides);
        ClaimAnalysis saved = claimAnalysisRepository.save(analysis);
        auditService.record(actor, "CLAIM_AI_ANALYZED", "CLAIM", String.valueOf(claimId),
                "Status: " + saved.getAnalysisStatus() + ", Prediction: " + saved.getPrediction());
        return toAnalysisResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<ClaimAnalysisResponse> getAnalyses(Long claimId) {
        findEntity(claimId);
        return claimAnalysisRepository.findByClaimIdOrderByAnalyzedAtDesc(claimId).stream()
                .map(this::toAnalysisResponse)
                .toList();
    }

    public Claim findEntity(Long id) {
        return claimRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Claim not found with id: " + id));
    }

    private ClaimResponse toResponse(Claim c) {
        return ClaimResponse.builder()
                .id(c.getId())
                .claimNumber(c.getClaimNumber())
                .patientId(c.getPatient().getId())
                .patientName(c.getPatient().getFirstName() + " " + c.getPatient().getLastName())
                .invoiceId(c.getInvoice().getId())
                .invoiceNumber(c.getInvoice().getInvoiceNumber())
                .policyId(c.getPolicy().getId())
                .policyNumber(c.getPolicy().getPolicyNumber())
                .insuranceProviderName(c.getPolicy().getProvider().getName())
                .diagnosisCode(c.getDiagnosisCode())
                .procedureCode(c.getProcedureCode())
                .claimAmount(c.getClaimAmount())
                .approvedAmount(c.getApprovedAmount())
                .status(c.getStatus())
                .submittedDate(c.getSubmittedDate())
                .adjudicatedDate(c.getAdjudicatedDate())
                .denialReason(c.getDenialReason())
                .statusHistory(c.getStatusHistory())
                .createdAt(c.getCreatedAt())
                .build();
    }

    private ClaimAnalysisResponse toAnalysisResponse(ClaimAnalysis a) {
        return ClaimAnalysisResponse.builder()
                .id(a.getId())
                .claimId(a.getClaim().getId())
                .claimNumber(a.getClaim().getClaimNumber())
                .prediction(a.getPrediction())
                .riskScore(a.getRiskScore())
                .explanation(a.getExplanation())
                .rawResponse(a.getRawResponse())
                .analyzerServiceUrl(a.getAnalyzerServiceUrl())
                .analysisStatus(a.getAnalysisStatus())
                .analyzedAt(a.getAnalyzedAt())
                .build();
    }
}
