package com.healthcare.rcm.service;

import com.healthcare.rcm.dto.request.LoginRequest;
import com.healthcare.rcm.dto.request.RegisterRequest;
import com.healthcare.rcm.dto.response.AuthResponse;
import com.healthcare.rcm.dto.response.UserProfileResponse;
import com.healthcare.rcm.entity.Role;
import com.healthcare.rcm.entity.User;
import com.healthcare.rcm.exception.BadRequestException;
import com.healthcare.rcm.exception.DuplicateResourceException;
import com.healthcare.rcm.exception.ResourceNotFoundException;
import com.healthcare.rcm.repository.RoleRepository;
import com.healthcare.rcm.repository.UserRepository;
import com.healthcare.rcm.security.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtTokenProvider jwtTokenProvider;
    private final AuditService auditService;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String normalizedUsername = request.getUsername().trim().toLowerCase();
        String normalizedEmail = request.getEmail().trim().toLowerCase();

        if (userRepository.existsByUsername(normalizedUsername)) {
            throw new DuplicateResourceException("Username is already taken: " + normalizedUsername);
        }
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new DuplicateResourceException("Email is already registered: " + normalizedEmail);
        }

        String requestedRole = (request.getRole() == null || request.getRole().isBlank())
                ? "BILLING_STAFF"
                : request.getRole().trim().toUpperCase();
        String roleName = requestedRole.startsWith("ROLE_") ? requestedRole : "ROLE_" + requestedRole;

        Role role = roleRepository.findByName(roleName)
                .orElseThrow(() -> new BadRequestException(
                        "Invalid role '" + requestedRole + "'. Allowed roles: ADMIN, DOCTOR, BILLING_STAFF, INSURANCE_STAFF"
                ));

        User user = User.builder()
                .username(normalizedUsername)
                .email(normalizedEmail)
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .fullName(request.getFullName().trim())
                .active(true)
                .roles(Set.of(role))
                .build();

        User saved = userRepository.save(user);
        auditService.record(saved.getUsername(), "USER_REGISTERED", "USER", String.valueOf(saved.getId()), "Role: " + roleName);

        String token = jwtTokenProvider.generateTokenForUsername(saved.getUsername(), List.of(roleName));
        return AuthResponse.builder()
                .token(token)
                .tokenType("Bearer")
                .username(saved.getUsername())
                .email(saved.getEmail())
                .fullName(saved.getFullName())
                .roles(Set.of(roleName))
                .build();
    }

    public AuthResponse login(LoginRequest request) {
        String normalizedUsername = request.getUsername().trim().toLowerCase();

        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(normalizedUsername, request.getPassword())
        );

        User user = userRepository.findByUsername(normalizedUsername)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + normalizedUsername));

        String token = jwtTokenProvider.generateToken(authentication);
        Set<String> roleNames = user.getRoles().stream()
                .map(Role::getName)
                .collect(Collectors.toSet());

        auditService.record(user.getUsername(), "USER_LOGIN", "USER", String.valueOf(user.getId()), "Login successful");

        return AuthResponse.builder()
                .token(token)
                .tokenType("Bearer")
                .username(user.getUsername())
                .email(user.getEmail())
                .fullName(user.getFullName())
                .roles(roleNames)
                .build();
    }

    public UserProfileResponse getCurrentUser(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));

        Set<String> roleNames = user.getRoles().stream()
                .map(Role::getName)
                .collect(Collectors.toSet());

        return UserProfileResponse.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .fullName(user.getFullName())
                .active(user.getActive())
                .roles(roleNames)
                .build();
    }
}
