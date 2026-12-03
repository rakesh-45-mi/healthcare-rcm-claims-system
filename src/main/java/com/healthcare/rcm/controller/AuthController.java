package com.healthcare.rcm.controller;

import com.healthcare.rcm.dto.request.LoginRequest;
import com.healthcare.rcm.dto.request.RegisterRequest;
import com.healthcare.rcm.dto.response.AuthResponse;
import com.healthcare.rcm.dto.response.UserProfileResponse;
import com.healthcare.rcm.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Tag(name = "Authentication", description = "User registration, JWT login, profile, and role checks")
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    @Operation(summary = "Register a new user", description = "Creates a user account with BCrypt-hashed password and returns a JWT token.")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request));
    }

    @PostMapping("/login")
    @Operation(summary = "Login with username and password", description = "Authenticates credentials and returns a Bearer JWT token.")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @GetMapping("/me")
    @Operation(summary = "Get current authenticated user", description = "Requires a valid Bearer JWT token.")
    public ResponseEntity<UserProfileResponse> me(Authentication authentication) {
        return ResponseEntity.ok(authService.getCurrentUser(authentication.getName()));
    }

    @GetMapping("/admin-check")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Verify ADMIN role access", description = "Accessible only by users with the ADMIN role.")
    public ResponseEntity<Map<String, String>> adminCheck(Authentication authentication) {
        return ResponseEntity.ok(Map.of(
                "status", "AUTHORIZED",
                "username", authentication.getName(),
                "message", "Admin access confirmed"
        ));
    }
}
