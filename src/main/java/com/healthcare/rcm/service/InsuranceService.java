package com.healthcare.rcm.service;

import com.healthcare.rcm.dto.request.InsurancePolicyRequest;
import com.healthcare.rcm.dto.request.InsuranceProviderRequest;
import com.healthcare.rcm.dto.response.InsurancePolicyResponse;
import com.healthcare.rcm.dto.response.InsuranceProviderResponse;
import com.healthcare.rcm.entity.InsurancePolicy;
import com.healthcare.rcm.entity.InsuranceProvider;
import com.healthcare.rcm.entity.Patient;
import com.healthcare.rcm.exception.BadRequestException;
import com.healthcare.rcm.exception.DuplicateResourceException;
import com.healthcare.rcm.exception.ResourceNotFoundException;
import com.healthcare.rcm.repository.InsurancePolicyRepository;
import com.healthcare.rcm.repository.InsuranceProviderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class InsuranceService {

    private final InsuranceProviderRepository providerRepository;
    private final InsurancePolicyRepository policyRepository;
    private final PatientService patientService;
    private final AuditService auditService;

    @Transactional
    public InsuranceProviderResponse createProvider(InsuranceProviderRequest request, String actor) {
        if (providerRepository.existsByNameIgnoreCase(request.getName().trim())) {
            throw new DuplicateResourceException("Insurance provider already exists: " + request.getName());
        }

        String code = "INS-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        InsuranceProvider provider = InsuranceProvider.builder()
                .providerCode(code)
                .name(request.getName().trim())
                .contactEmail(request.getContactEmail())
                .contactPhone(request.getContactPhone())
                .address(request.getAddress())
                .active(true)
                .build();

        InsuranceProvider saved = providerRepository.save(provider);
        auditService.record(actor, "INSURANCE_PROVIDER_CREATED", "INSURANCE_PROVIDER", String.valueOf(saved.getId()), saved.getName());
        return toProviderResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<InsuranceProviderResponse> listProviders() {
        return providerRepository.findAll().stream().map(this::toProviderResponse).toList();
    }

    @Transactional
    public InsurancePolicyResponse createPolicy(InsurancePolicyRequest request, String actor) {
        if (policyRepository.existsByPolicyNumber(request.getPolicyNumber().trim())) {
            throw new DuplicateResourceException("Policy number already exists: " + request.getPolicyNumber());
        }
        if (!request.getExpirationDate().isAfter(request.getEffectiveDate())) {
            throw new BadRequestException("Policy expiration date must be after effective date.");
        }

        Patient patient = patientService.findEntity(request.getPatientId());
        InsuranceProvider provider = providerRepository.findById(request.getProviderId())
                .orElseThrow(() -> new ResourceNotFoundException("Insurance provider not found with id: " + request.getProviderId()));

        InsurancePolicy policy = InsurancePolicy.builder()
                .policyNumber(request.getPolicyNumber().trim())
                .patient(patient)
                .provider(provider)
                .planName(request.getPlanName().trim())
                .coveragePercentage(request.getCoveragePercentage())
                .deductibleAmount(request.getDeductibleAmount())
                .maxCoverageAmount(request.getMaxCoverageAmount())
                .effectiveDate(request.getEffectiveDate())
                .expirationDate(request.getExpirationDate())
                .status("ACTIVE")
                .build();

        InsurancePolicy saved = policyRepository.save(policy);
        auditService.record(actor, "INSURANCE_POLICY_CREATED", "INSURANCE_POLICY", String.valueOf(saved.getId()), saved.getPolicyNumber());
        return toPolicyResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<InsurancePolicyResponse> listPoliciesByPatient(Long patientId) {
        return policyRepository.findByPatientId(patientId).stream().map(this::toPolicyResponse).toList();
    }

    @Transactional(readOnly = true)
    public InsurancePolicyResponse getPolicyById(Long id) {
        return toPolicyResponse(findPolicyEntity(id));
    }

    public InsurancePolicy findPolicyEntity(Long id) {
        return policyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Insurance policy not found with id: " + id));
    }

    private InsuranceProviderResponse toProviderResponse(InsuranceProvider p) {
        return InsuranceProviderResponse.builder()
                .id(p.getId())
                .providerCode(p.getProviderCode())
                .name(p.getName())
                .contactEmail(p.getContactEmail())
                .contactPhone(p.getContactPhone())
                .address(p.getAddress())
                .active(p.getActive())
                .createdAt(p.getCreatedAt())
                .build();
    }

    private InsurancePolicyResponse toPolicyResponse(InsurancePolicy p) {
        return InsurancePolicyResponse.builder()
                .id(p.getId())
                .policyNumber(p.getPolicyNumber())
                .patientId(p.getPatient().getId())
                .patientName(p.getPatient().getFirstName() + " " + p.getPatient().getLastName())
                .providerId(p.getProvider().getId())
                .providerName(p.getProvider().getName())
                .planName(p.getPlanName())
                .coveragePercentage(p.getCoveragePercentage())
                .deductibleAmount(p.getDeductibleAmount())
                .maxCoverageAmount(p.getMaxCoverageAmount())
                .effectiveDate(p.getEffectiveDate())
                .expirationDate(p.getExpirationDate())
                .status(p.getStatus())
                .createdAt(p.getCreatedAt())
                .build();
    }
}
