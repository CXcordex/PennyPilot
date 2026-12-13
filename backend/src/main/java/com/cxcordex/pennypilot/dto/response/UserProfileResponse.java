package com.cxcordex.pennypilot.dto.response;

import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder
public class UserProfileResponse {
    private final Long id;
    private final String fullName;
    private final String email;
    private final boolean emailVerified;
    private final boolean hasProfileImage;
    private final String profileImageUrl;
    private final Instant createdAt;
    private final Instant updatedAt;
}
