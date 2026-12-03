package com.healthcare.rcm.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
public class PatientRequest {

    @NotBlank(message = "First name is required")
    @Size(max = 100)
    private String firstName;

    @NotBlank(message = "Last name is required")
    @Size(max = 100)
    private String lastName;

    @NotNull(message = "Date of birth is required")
    @Past(message = "Date of birth must be in the past")
    private LocalDate dateOfBirth;

    @Size(max = 20)
    private String gender;

    @NotBlank(message = "Phone number is required")
    @Size(max = 30)
    private String phone;

    @Email(message = "Email must be valid")
    @Size(max = 150)
    private String email;

    @Size(max = 255)
    private String address;

    @Size(max = 150)
    private String emergencyContactName;

    @Size(max = 30)
    private String emergencyContactPhone;
}
