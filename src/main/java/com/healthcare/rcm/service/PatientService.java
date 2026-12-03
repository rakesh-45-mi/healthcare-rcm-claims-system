package com.healthcare.rcm.service;

import com.healthcare.rcm.dto.request.PatientRequest;
import com.healthcare.rcm.dto.response.PatientResponse;
import com.healthcare.rcm.entity.Patient;
import com.healthcare.rcm.exception.ResourceNotFoundException;
import com.healthcare.rcm.repository.PatientRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PatientService {

    private final PatientRepository patientRepository;
    private final AuditService auditService;

    @Transactional
    public PatientResponse create(PatientRequest request, String actor) {
        String code = "PAT-" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE)
                + "-" + UUID.randomUUID().toString().substring(0, 4).toUpperCase();

        Patient patient = Patient.builder()
                .patientCode(code)
                .firstName(request.getFirstName().trim())
                .lastName(request.getLastName().trim())
                .dateOfBirth(request.getDateOfBirth())
                .gender(request.getGender())
                .phone(request.getPhone().trim())
                .email(request.getEmail())
                .address(request.getAddress())
                .emergencyContactName(request.getEmergencyContactName())
                .emergencyContactPhone(request.getEmergencyContactPhone())
                .build();

        Patient saved = patientRepository.save(patient);
        auditService.record(actor, "PATIENT_CREATED", "PATIENT", String.valueOf(saved.getId()), "Code: " + code);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public Page<PatientResponse> list(String search, Pageable pageable) {
        Page<Patient> page = (search == null || search.isBlank())
                ? patientRepository.findAll(pageable)
                : patientRepository.search(search.trim(), pageable);
        return page.map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public PatientResponse getById(Long id) {
        return toResponse(findEntity(id));
    }

    @Transactional
    public PatientResponse update(Long id, PatientRequest request, String actor) {
        Patient patient = findEntity(id);
        patient.setFirstName(request.getFirstName().trim());
        patient.setLastName(request.getLastName().trim());
        patient.setDateOfBirth(request.getDateOfBirth());
        patient.setGender(request.getGender());
        patient.setPhone(request.getPhone().trim());
        patient.setEmail(request.getEmail());
        patient.setAddress(request.getAddress());
        patient.setEmergencyContactName(request.getEmergencyContactName());
        patient.setEmergencyContactPhone(request.getEmergencyContactPhone());

        Patient saved = patientRepository.save(patient);
        auditService.record(actor, "PATIENT_UPDATED", "PATIENT", String.valueOf(saved.getId()), "Updated patient details");
        return toResponse(saved);
    }

    @Transactional
    public void delete(Long id, String actor) {
        Patient patient = findEntity(id);
        patientRepository.delete(patient);
        auditService.record(actor, "PATIENT_DELETED", "PATIENT", String.valueOf(id), "Deleted patient " + patient.getPatientCode());
    }

    public Patient findEntity(Long id) {
        return patientRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found with id: " + id));
    }

    private PatientResponse toResponse(Patient p) {
        return PatientResponse.builder()
                .id(p.getId())
                .patientCode(p.getPatientCode())
                .firstName(p.getFirstName())
                .lastName(p.getLastName())
                .dateOfBirth(p.getDateOfBirth())
                .gender(p.getGender())
                .phone(p.getPhone())
                .email(p.getEmail())
                .address(p.getAddress())
                .emergencyContactName(p.getEmergencyContactName())
                .emergencyContactPhone(p.getEmergencyContactPhone())
                .createdAt(p.getCreatedAt())
                .updatedAt(p.getUpdatedAt())
                .build();
    }
}
