package com.healthcare.rcm.dto.response;

import lombok.Builder;
import lombok.Getter;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Builder
public class PatientResponse {
    private final Long id;
    private final String patientCode;
    private final String firstName;
    private final String lastName;
    private final LocalDate dateOfBirth;
    private final String gender;
    private final String phone;
    private final String email;
    private final String address;
    private final String emergencyContactName;
    private final String emergencyContactPhone;
    private final LocalDateTime createdAt;
    private final LocalDateTime updatedAt;
}
