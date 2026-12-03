package com.healthcare.rcm.dto.response;

import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class AppointmentResponse {
    private final Long id;
    private final String appointmentCode;
    private final Long patientId;
    private final String patientName;
    private final Long doctorId;
    private final String doctorName;
    private final String doctorSpecialization;
    private final LocalDateTime appointmentDateTime;
    private final String status;
    private final String reason;
    private final String notes;
    private final LocalDateTime createdAt;
}
