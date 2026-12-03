package com.healthcare.rcm.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class DoctorRequest {

    @NotBlank(message = "First name is required")
    @Size(max = 100)
    private String firstName;

    @NotBlank(message = "Last name is required")
    @Size(max = 100)
    private String lastName;

    @NotBlank(message = "Specialization is required")
    @Size(max = 120)
    private String specialization;

    @NotBlank(message = "License number is required")
    @Size(max = 80)
    private String licenseNumber;

    @Size(max = 30)
    private String phone;

    @Email(message = "Email must be valid")
    @Size(max = 150)
    private String email;

    @Size(max = 255)
    private String availabilitySchedule;

    private Boolean active;
}
