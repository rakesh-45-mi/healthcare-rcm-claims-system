package com.healthcare.rcm.service;

import com.healthcare.rcm.dto.request.DoctorRequest;
import com.healthcare.rcm.dto.response.DoctorResponse;
import com.healthcare.rcm.entity.Doctor;
import com.healthcare.rcm.exception.DuplicateResourceException;
import com.healthcare.rcm.exception.ResourceNotFoundException;
import com.healthcare.rcm.repository.DoctorRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DoctorService {

    private final DoctorRepository doctorRepository;
    private final AuditService auditService;

    @Transactional
    public DoctorResponse create(DoctorRequest request, String actor) {
        if (doctorRepository.existsByLicenseNumber(request.getLicenseNumber().trim())) {
            throw new DuplicateResourceException("Doctor license number already exists: " + request.getLicenseNumber());
        }
        if (request.getEmail() != null && !request.getEmail().isBlank()
                && doctorRepository.existsByEmail(request.getEmail().trim().toLowerCase())) {
            throw new DuplicateResourceException("Doctor email already exists: " + request.getEmail());
        }

        String code = "DOC-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        Doctor doctor = Doctor.builder()
                .doctorCode(code)
                .firstName(request.getFirstName().trim())
                .lastName(request.getLastName().trim())
                .specialization(request.getSpecialization().trim())
                .licenseNumber(request.getLicenseNumber().trim())
                .phone(request.getPhone())
                .email(request.getEmail() != null ? request.getEmail().trim().toLowerCase() : null)
                .availabilitySchedule(request.getAvailabilitySchedule())
                .active(request.getActive() == null || request.getActive())
                .build();

        Doctor saved = doctorRepository.save(doctor);
        auditService.record(actor, "DOCTOR_CREATED", "DOCTOR", String.valueOf(saved.getId()), "Code: " + code);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public Page<DoctorResponse> list(String specialization, Pageable pageable) {
        Page<Doctor> page = (specialization == null || specialization.isBlank())
                ? doctorRepository.findAll(pageable)
                : doctorRepository.findBySpecializationContainingIgnoreCase(specialization.trim(), pageable);
        return page.map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public DoctorResponse getById(Long id) {
        return toResponse(findEntity(id));
    }

    @Transactional
    public DoctorResponse update(Long id, DoctorRequest request, String actor) {
        Doctor doctor = findEntity(id);
        doctor.setFirstName(request.getFirstName().trim());
        doctor.setLastName(request.getLastName().trim());
        doctor.setSpecialization(request.getSpecialization().trim());
        doctor.setPhone(request.getPhone());
        doctor.setAvailabilitySchedule(request.getAvailabilitySchedule());
        if (request.getActive() != null) {
            doctor.setActive(request.getActive());
        }
        Doctor saved = doctorRepository.save(doctor);
        auditService.record(actor, "DOCTOR_UPDATED", "DOCTOR", String.valueOf(saved.getId()), "Updated doctor details");
        return toResponse(saved);
    }

    public Doctor findEntity(Long id) {
        return doctorRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor not found with id: " + id));
    }

    private DoctorResponse toResponse(Doctor d) {
        return DoctorResponse.builder()
                .id(d.getId())
                .doctorCode(d.getDoctorCode())
                .firstName(d.getFirstName())
                .lastName(d.getLastName())
                .specialization(d.getSpecialization())
                .licenseNumber(d.getLicenseNumber())
                .phone(d.getPhone())
                .email(d.getEmail())
                .availabilitySchedule(d.getAvailabilitySchedule())
                .active(d.getActive())
                .createdAt(d.getCreatedAt())
                .build();
    }
}
