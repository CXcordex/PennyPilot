package com.cxcordex.pennypilot.dto.request;

import com.cxcordex.pennypilot.enums.CategoryType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CategoryRequest {

    @NotBlank(message = "Category name is required")
    @Size(min = 2, max = 80, message = "Category name must be between 2 and 80 characters")
    private String name;

    @NotNull(message = "Category type is required (INCOME or EXPENSE)")
    private CategoryType type;

    @NotBlank(message = "Category icon is required")
    @Size(max = 32, message = "Category icon must not exceed 32 characters")
    private String icon;
}
