package com.cxcordex.pennypilot.dto.response;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@Builder
public class TrendPointResponse {
    private final String label;
    private final String date;
    private final BigDecimal income;
    private final BigDecimal expense;
}
