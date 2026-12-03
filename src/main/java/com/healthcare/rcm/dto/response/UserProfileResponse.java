package com.healthcare.rcm.dto.response;

import lombok.Builder;
import lombok.Getter;

import java.util.Set;

@Getter
@Builder
public class UserProfileResponse {
    private final Long id;
    private final String username;
    private final String email;
    private final String fullName;
    private final Boolean active;
    private final Set<String> roles;
}
