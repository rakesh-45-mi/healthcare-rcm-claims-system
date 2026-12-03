package com.healthcare.rcm.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AppointmentStatusUpdateRequest {

    @NotBlank(message = "Status is required (SCHEDULED, COMPLETED, CANCELLED, NO_SHOW)")
    private String status;

    private String notes;
}
