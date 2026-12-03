package com.healthcare.rcm.controller;

import com.healthcare.rcm.dto.request.AppointmentRequest;
import com.healthcare.rcm.dto.request.AppointmentStatusUpdateRequest;
import com.healthcare.rcm.dto.response.AppointmentResponse;
import com.healthcare.rcm.service.AppointmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/appointments")
@RequiredArgsConstructor
@Tag(name = "Appointments", description = "Appointment booking, status updates, and cancellation")
public class AppointmentController {

    private final AppointmentService appointmentService;

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'DOCTOR', 'BILLING_STAFF')")
    @Operation(summary = "Book a new appointment")
    public ResponseEntity<AppointmentResponse> book(@Valid @RequestBody AppointmentRequest request, Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED).body(appointmentService.book(request, auth.getName()));
    }

    @GetMapping
    @Operation(summary = "List appointments with optional patientId or doctorId filter")
    public ResponseEntity<Page<AppointmentResponse>> list(
            @RequestParam(required = false) Long patientId,
            @RequestParam(required = false) Long doctorId,
            @PageableDefault(size = 20, sort = "appointmentDateTime") Pageable pageable
    ) {
        return ResponseEntity.ok(appointmentService.list(patientId, doctorId, pageable));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get an appointment by ID")
    public ResponseEntity<AppointmentResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(appointmentService.getById(id));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN', 'DOCTOR', 'BILLING_STAFF')")
    @Operation(summary = "Update appointment status")
    public ResponseEntity<AppointmentResponse> updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody AppointmentStatusUpdateRequest request,
            Authentication auth
    ) {
        return ResponseEntity.ok(appointmentService.updateStatus(id, request, auth.getName()));
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAnyRole('ADMIN', 'DOCTOR', 'BILLING_STAFF')")
    @Operation(summary = "Cancel an appointment")
    public ResponseEntity<AppointmentResponse> cancel(@PathVariable Long id, Authentication auth) {
        return ResponseEntity.ok(appointmentService.cancel(id, auth.getName()));
    }
}
