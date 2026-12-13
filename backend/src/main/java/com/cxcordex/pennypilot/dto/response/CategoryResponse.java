package com.cxcordex.pennypilot.dto.response;

import com.cxcordex.pennypilot.enums.CategoryType;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder
public class CategoryResponse {
    private final Long id;
    private final String name;
    private final CategoryType type;
    private final String icon;
    private final long transactionCount;
    private final Instant createdAt;
    private final Instant updatedAt;
}
