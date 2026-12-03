package com.healthcare.rcm.dto.response;

import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class InsuranceProviderResponse {
    private final Long id;
    private final String providerCode;
    private final String name;
    private final String contactEmail;
    private final String contactPhone;
    private final String address;
    private final Boolean active;
    private final LocalDateTime createdAt;
}
