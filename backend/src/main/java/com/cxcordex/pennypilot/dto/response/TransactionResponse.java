package com.cxcordex.pennypilot.dto.response;

import com.cxcordex.pennypilot.enums.CategoryType;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Getter
@Builder
public class TransactionResponse {
    private final Long id;
    private final CategoryType type;
    private final String name;
    private final BigDecimal amount;
    private final LocalDate date;
    private final String description;
    private final Long categoryId;
    private final String categoryName;
    private final String categoryIcon;
    private final Instant createdAt;
    private final Instant updatedAt;
}
