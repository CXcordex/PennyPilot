package com.cxcordex.pennypilot.dto.response;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@Builder
public class CategorySummaryResponse {
    private final Long categoryId;
    private final String categoryName;
    private final String categoryIcon;
    private final BigDecimal totalAmount;
    private final long count;
    private final double percentage;
}
