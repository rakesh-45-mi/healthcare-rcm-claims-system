package com.healthcare.rcm.controller;

import com.healthcare.rcm.dto.request.DoctorRequest;
import com.healthcare.rcm.dto.response.DoctorResponse;
import com.healthcare.rcm.service.DoctorService;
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
@RequestMapping("/api/v1/doctors")
@RequiredArgsConstructor
@Tag(name = "Doctors", description = "Doctor directory, specialization, and availability management")
public class DoctorController {

    private final DoctorService doctorService;

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Add a new doctor (ADMIN only)")
    public ResponseEntity<DoctorResponse> create(@Valid @RequestBody DoctorRequest request, Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED).body(doctorService.create(request, auth.getName()));
    }

    @GetMapping
    @Operation(summary = "List doctors with optional specialization filter")
    public ResponseEntity<Page<DoctorResponse>> list(
            @RequestParam(required = false) String specialization,
            @PageableDefault(size = 20, sort = "id") Pageable pageable
    ) {
        return ResponseEntity.ok(doctorService.list(specialization, pageable));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a doctor by ID")
    public ResponseEntity<DoctorResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(doctorService.getById(id));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Update a doctor (ADMIN only)")
    public ResponseEntity<DoctorResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody DoctorRequest request,
            Authentication auth
    ) {
        return ResponseEntity.ok(doctorService.update(id, request, auth.getName()));
    }
}
