package com.healthcare.rcm.dto.response;

import lombok.Builder;
import lombok.Getter;

import java.util.Set;

@Getter
@Builder
public class AuthResponse {
    private final String token;
    private final String tokenType;
    private final String username;
    private final String email;
    private final String fullName;
    private final Set<String> roles;
}
