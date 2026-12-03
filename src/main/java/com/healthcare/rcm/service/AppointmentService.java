package com.healthcare.rcm.service;

import com.healthcare.rcm.dto.request.AppointmentRequest;
import com.healthcare.rcm.dto.request.AppointmentStatusUpdateRequest;
import com.healthcare.rcm.dto.response.AppointmentResponse;
import com.healthcare.rcm.entity.Appointment;
import com.healthcare.rcm.entity.Doctor;
import com.healthcare.rcm.entity.Patient;
import com.healthcare.rcm.exception.BadRequestException;
import com.healthcare.rcm.exception.DuplicateResourceException;
import com.healthcare.rcm.exception.ResourceNotFoundException;
import com.healthcare.rcm.repository.AppointmentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AppointmentService {

    private static final Set<String> VALID_STATUSES = Set.of("SCHEDULED", "COMPLETED", "CANCELLED", "NO_SHOW");

    private final AppointmentRepository appointmentRepository;
    private final PatientService patientService;
    private final DoctorService doctorService;
    private final AuditService auditService;

    @Transactional
    public AppointmentResponse book(AppointmentRequest request, String actor) {
        Patient patient = patientService.findEntity(request.getPatientId());
        Doctor doctor = doctorService.findEntity(request.getDoctorId());

        if (!Boolean.TRUE.equals(doctor.getActive())) {
            throw new BadRequestException("Doctor is currently inactive and cannot accept appointments.");
        }

        boolean slotTaken = appointmentRepository.existsByDoctorIdAndAppointmentDateTimeAndStatusNot(
                doctor.getId(), request.getAppointmentDateTime(), "CANCELLED"
        );
        if (slotTaken) {
            throw new DuplicateResourceException("Doctor already has an appointment scheduled at this date and time.");
        }

        String code = "APT-" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE)
                + "-" + UUID.randomUUID().toString().substring(0, 4).toUpperCase();

        Appointment appointment = Appointment.builder()
                .appointmentCode(code)
                .patient(patient)
                .doctor(doctor)
                .appointmentDateTime(request.getAppointmentDateTime())
                .status("SCHEDULED")
                .reason(request.getReason())
                .notes(request.getNotes())
                .build();

        Appointment saved = appointmentRepository.save(appointment);
        auditService.record(actor, "APPOINTMENT_BOOKED", "APPOINTMENT", String.valueOf(saved.getId()), "Code: " + code);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public Page<AppointmentResponse> list(Long patientId, Long doctorId, Pageable pageable) {
        Page<Appointment> page;
        if (patientId != null) {
            page = appointmentRepository.findByPatientId(patientId, pageable);
        } else if (doctorId != null) {
            page = appointmentRepository.findByDoctorId(doctorId, pageable);
        } else {
            page = appointmentRepository.findAll(pageable);
        }
        return page.map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public AppointmentResponse getById(Long id) {
        return toResponse(findEntity(id));
    }

    @Transactional
    public AppointmentResponse updateStatus(Long id, AppointmentStatusUpdateRequest request, String actor) {
        String normalized = request.getStatus().trim().toUpperCase();
        if (!VALID_STATUSES.contains(normalized)) {
            throw new BadRequestException("Invalid status. Allowed: " + VALID_STATUSES);
        }
        Appointment appointment = findEntity(id);
        appointment.setStatus(normalized);
        if (request.getNotes() != null) {
            appointment.setNotes(request.getNotes());
        }
        Appointment saved = appointmentRepository.save(appointment);
        auditService.record(actor, "APPOINTMENT_STATUS_UPDATED", "APPOINTMENT", String.valueOf(id), "Status: " + normalized);
        return toResponse(saved);
    }

    @Transactional
    public AppointmentResponse cancel(Long id, String actor) {
        Appointment appointment = findEntity(id);
        appointment.setStatus("CANCELLED");
        Appointment saved = appointmentRepository.save(appointment);
        auditService.record(actor, "APPOINTMENT_CANCELLED", "APPOINTMENT", String.valueOf(id), "Appointment cancelled");
        return toResponse(saved);
    }

    public Appointment findEntity(Long id) {
        return appointmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found with id: " + id));
    }

    private AppointmentResponse toResponse(Appointment a) {
        return AppointmentResponse.builder()
                .id(a.getId())
                .appointmentCode(a.getAppointmentCode())
                .patientId(a.getPatient().getId())
                .patientName(a.getPatient().getFirstName() + " " + a.getPatient().getLastName())
                .doctorId(a.getDoctor().getId())
                .doctorName("Dr. " + a.getDoctor().getFirstName() + " " + a.getDoctor().getLastName())
                .doctorSpecialization(a.getDoctor().getSpecialization())
                .appointmentDateTime(a.getAppointmentDateTime())
                .status(a.getStatus())
                .reason(a.getReason())
                .notes(a.getNotes())
                .createdAt(a.getCreatedAt())
                .build();
    }
}
