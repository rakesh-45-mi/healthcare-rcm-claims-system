package com.healthcare.rcm.dto.response;

import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class DoctorResponse {
    private final Long id;
    private final String doctorCode;
    private final String firstName;
    private final String lastName;
    private final String specialization;
    private final String licenseNumber;
    private final String phone;
    private final String email;
    private final String availabilitySchedule;
    private final Boolean active;
    private final LocalDateTime createdAt;
}
