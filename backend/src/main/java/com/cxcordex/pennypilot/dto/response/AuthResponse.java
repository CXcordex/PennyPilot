package com.cxcordex.pennypilot.dto.response;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class AuthResponse {
    private final String token;
    private final String tokenType;
    private final long expiresInMs;
    private final UserProfileResponse user;
}
