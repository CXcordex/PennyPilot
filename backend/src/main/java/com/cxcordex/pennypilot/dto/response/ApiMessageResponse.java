package com.cxcordex.pennypilot.dto.response;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class ApiMessageResponse {
    private final boolean success;
    private final String message;
}
